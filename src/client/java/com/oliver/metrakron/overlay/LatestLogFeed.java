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
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Reads a bounded tail of the instance log off the overlay's presentation thread. */
public final class LatestLogFeed implements AutoCloseable {
    static final int MAX_BYTES = 128 * 1024;
    public static final int MAX_LINES = 20;
    static final int MAX_LINE_CHARS = 512;
    public enum State { WAITING, READY, UNAVAILABLE }
    public record Snapshot(State state, List<String> lines) {}

    private final Path path;
    private final ScheduledExecutorService executor;
    private volatile Snapshot snapshot = new Snapshot(State.WAITING, List.of());
    private ByteBuffer lastRead;
    private long lastOffset;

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
                // Size and mtime can both survive a rewrite or replacement.
                if (start == lastOffset && data.equals(lastRead)) return;
                lastRead = data.asReadOnlyBuffer();
                lastOffset = start;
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
                List<String> lines = text.lines().filter(line -> !line.isBlank()).toList();
                snapshot = new Snapshot(State.READY, lines.subList(Math.max(0, lines.size() - MAX_LINES), lines.size())
                        .stream().map(LatestLogFeed::limitLine).toList());
            }
        } catch (NoSuchFileException missing) {
            setUnavailable(State.WAITING);
        } catch (IOException | SecurityException unavailable) {
            setUnavailable(State.UNAVAILABLE);
        }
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
        if (snapshot.state() != state) snapshot = new Snapshot(state, List.of());
    }

    @Override public void close() { executor.shutdownNow(); }
}
