package com.oliver.metrakron.overlay;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Reads a bounded tail of the instance log off the overlay's presentation thread. */
public final class LatestLogFeed implements AutoCloseable {
    static final int MAX_BYTES = 128 * 1024;
    public static final int MAX_LINES = 20;
    private static final int MAX_PINNED_ERRORS = 5;
    static final int MAX_LINE_CHARS = 512;
    public enum State { WAITING, READY, UNAVAILABLE }
    public record Snapshot(State state, List<LoadingLogLine> recent, List<LoadingLogLine> errors) {
        public List<LoadingLogLine> displayLines(int limit) {
            if (limit <= 0) return List.of();
            int pinnedRows = Math.min(errors.size(), Math.max(1, limit / 4));
            int recentRows = Math.min(recent.size(), limit - pinnedRows);
            var live = recent.subList(recent.size() - recentRows, recent.size());
            if (pinnedRows == 0) return live;
            var rows = new ArrayList<LoadingLogLine>(pinnedRows + recentRows);
            rows.addAll(errors.subList(errors.size() - pinnedRows, errors.size()));
            rows.addAll(live);
            return List.copyOf(rows);
        }
    }

    private final Path path;
    private final ScheduledExecutorService executor;
    private volatile Snapshot snapshot = new Snapshot(State.WAITING, List.of(), List.of());
    private final Deque<LoadingLogLine> errors = new ArrayDeque<>(MAX_PINNED_ERRORS);
    private final byte[] linePrefix = new byte[MAX_LINE_CHARS * 4];
    private final ByteBuffer scanBuffer = ByteBuffer.allocate(32 * 1024);
    private ByteBuffer lastRead;
    private long lastOffset;
    private Object lastFileKey;
    private long scannedThrough;
    private int prefixLength;

    public LatestLogFeed(Path path) {
        this.path = path;
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "Metrakron loading log");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void start() {
        executor.scheduleWithFixedDelay(this::refresh, 0, 1, TimeUnit.SECONDS);
    }

    public Snapshot snapshot() { return snapshot; }

    void refresh() {
        try {
            var attributes = Files.readAttributes(path, BasicFileAttributes.class);
            if (!attributes.isRegularFile()) {
                setUnavailable(State.UNAVAILABLE);
                return;
            }
            // Open afresh so log rotation and truncation work on both Windows and Unix.
            try (var channel = FileChannel.open(path, StandardOpenOption.READ)) {
                long end = channel.size();
                long start = Math.max(0L, end - MAX_BYTES);
                // Include the preceding byte to recognise a complete first line at the boundary.
                long readFrom = Math.max(0L, start - 1);
                channel.position(readFrom);
                var data = ByteBuffer.allocate((int) (end - readFrom));
                while (data.hasRemaining() && channel.read(data) > 0) { }
                data.flip();
                Object fileKey = attributes.fileKey();
                if (!continuesLog(fileKey, readFrom, data)) resetErrors();
                else if (readFrom == lastOffset && data.equals(lastRead)) return;
                scanErrors(channel, readFrom, data.asReadOnlyBuffer());
                lastRead = data.asReadOnlyBuffer();
                lastOffset = readFrom;
                lastFileKey = fileKey;
                boolean boundary = start == 0 || (data.hasRemaining() && data.get() == '\n');
                if (!boundary) {
                    while (data.hasRemaining() && (data.get(data.position()) & 0xC0) == 0x80) data.get();
                }
                // A writer may have flushed just the first bytes of a UTF-8 character.
                // Leave that character pending until the next refresh.
                var chars = CharBuffer.allocate(data.remaining());
                StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPLACE)
                        .decode(data, chars, false);
                String text = chars.flip().toString();
                if (!boundary) {
                    int newline = text.indexOf('\n');
                    text = newline >= 0 && newline < text.length() - 1
                            ? text.substring(newline + 1) : "…" + text;
                }
                snapshot = new Snapshot(State.READY, recentRows(text), List.copyOf(errors));
            }
        } catch (NoSuchFileException missing) {
            setUnavailable(State.WAITING);
        } catch (IOException | SecurityException unavailable) {
            setUnavailable(State.UNAVAILABLE);
        }
    }

    private boolean continuesLog(Object fileKey, long offset, ByteBuffer data) {
        if (lastRead == null || !Objects.equals(lastFileKey, fileKey)
                || offset + data.remaining() < lastOffset + lastRead.remaining()) return false;
        long start = Math.max(offset, lastOffset);
        long end = lastOffset + lastRead.remaining();
        if (start >= end) return true;
        int count = (int) (end - start);
        return data.slice((int) (start - offset), count)
                .equals(lastRead.slice((int) (start - lastOffset), count));
    }

    private void scanErrors(FileChannel channel, long offset, ByteBuffer tail) throws IOException {
        // Scan each byte once for pinned errors, including bursts older than the live tail.
        while (scannedThrough < offset) {
            scanBuffer.clear();
            scanBuffer.limit((int) Math.min(scanBuffer.capacity(), offset - scannedThrough));
            if (channel.read(scanBuffer, scannedThrough) <= 0) throw new IOException("Log changed while reading");
            scanErrors(scanBuffer.flip());
        }
        tail.position((int) (scannedThrough - offset));
        scanErrors(tail);
    }

    private void scanErrors(ByteBuffer data) {
        scannedThrough += data.remaining();
        while (data.hasRemaining()) {
            byte next = data.get();
            if (next == '\n') {
                if (prefixLength > 0 && linePrefix[0] == '[') {
                    int length = linePrefix[prefixLength - 1] == '\r' ? prefixLength - 1 : prefixLength;
                    String line = new String(linePrefix, 0, length, StandardCharsets.UTF_8);
                    if (LogSeverity.headerLevel(line).orElse(LogSeverity.NORMAL) == LogSeverity.ERROR) {
                        if (errors.size() == MAX_PINNED_ERRORS) errors.removeFirst();
                        errors.addLast(new LoadingLogLine(limitLine(line), LogSeverity.ERROR));
                    }
                }
                prefixLength = 0;
            } else if (prefixLength < linePrefix.length) {
                linePrefix[prefixLength++] = next;
            }
        }
    }

    private static List<LoadingLogLine> recentRows(String text) {
        var rows = new ArrayDeque<LoadingLogLine>(MAX_LINES);
        LogSeverity severity = LogSeverity.NORMAL;
        var lines = text.lines().iterator();
        while (lines.hasNext()) {
            String line = lines.next();
            severity = LogSeverity.headerLevel(line).orElse(severity);
            if (!line.isBlank() && severity != LogSeverity.ERROR) {
                if (rows.size() == MAX_LINES) rows.removeFirst();
                rows.addLast(new LoadingLogLine(limitLine(line), severity));
            }
        }
        return List.copyOf(rows);
    }

    private static String limitLine(String line) {
        if (line.length() <= MAX_LINE_CHARS) return line;
        int left = MAX_LINE_CHARS / 2 - 1, right = line.length() - MAX_LINE_CHARS / 2;
        if (Character.isHighSurrogate(line.charAt(left - 1))) left--;
        if (Character.isLowSurrogate(line.charAt(right))) right++;
        return line.substring(0, left) + "…" + line.substring(right);
    }

    private void setUnavailable(State state) {
        lastRead = null;
        resetErrors();
        if (snapshot.state() != state) snapshot = new Snapshot(state, List.of(), List.of());
    }

    private void resetErrors() {
        errors.clear();
        scannedThrough = 0;
        prefixLength = 0;
    }

    @Override public void close() { executor.shutdownNow(); }
}
