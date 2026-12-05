package com.oliver.metrakron.overlay;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class LogExport {
    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("uuuuMMdd-HHmmss'Z'", Locale.ROOT).withZone(ZoneOffset.UTC);

    public enum Selection {
        WARNINGS, ERRORS, BOTH;

        private boolean includes(LogSeverity severity) {
            return switch (severity) {
                case WARN -> this != ERRORS;
                case ERROR -> this != WARNINGS;
                case NORMAL -> false;
            };
        }
    }

    private LogExport() {
    }

    /** Exports matching records from the current session, including their continuation lines. */
    public static Path write(Path gameDir, Selection selection) throws IOException {
        Path logs = gameDir.toAbsolutePath().resolve("logs");
        try (FileChannel source = FileChannel.open(logs.resolve("latest.log"), StandardOpenOption.READ)) {
            long snapshotSize = source.size();
            Path output = Files.createDirectories(logs.resolve("metrakron"));
            String prefix = "metrakron-" + selection.name().toLowerCase(Locale.ROOT) + "-"
                    + FILE_TIMESTAMP.format(Instant.now()) + "-";
            Path staged = Files.createTempFile(output, prefix, ".part");
            try {
                writeSnapshot(source, snapshotSize, selection, staged);
                String stagedName = staged.getFileName().toString();
                Path exported = output.resolve(stagedName.substring(0, stagedName.length() - ".part".length()) + ".txt");
                try {
                    return Files.move(staged, exported, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    return Files.move(staged, exported);
                }
            } catch (IOException | RuntimeException failure) {
                try {
                    Files.deleteIfExists(staged);
                } catch (IOException | RuntimeException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        }
    }

    private static void writeSnapshot(FileChannel source, long snapshotSize,
                                      Selection selection, Path staged) throws IOException {
        var decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        try (var bytes = new SnapshotInputStream(Channels.newInputStream(source), snapshotSize);
             var reader = new BufferedReader(new InputStreamReader(bytes, decoder));
             BufferedWriter writer = Files.newBufferedWriter(staged, StandardCharsets.UTF_8)) {
            boolean include = false;
            for (String line; (line = reader.readLine()) != null; ) {
                var level = LogSeverity.headerLevel(line);
                if (level.isPresent()) include = selection.includes(level.get());
                if (include) {
                    writer.write(line);
                    writer.write('\n');
                }
            }
        }
    }

    /** Keeps the read from following writes that arrive after the export starts. */
    private static final class SnapshotInputStream extends FilterInputStream {
        private long remaining;

        SnapshotInputStream(InputStream in, long size) {
            super(in);
            remaining = size;
        }

        @Override public int read() throws IOException {
            if (remaining == 0) return -1;
            int value = in.read();
            if (value >= 0) remaining--;
            return value;
        }

        @Override public int read(byte[] buffer, int offset, int length) throws IOException {
            if (length == 0) return 0;
            if (remaining == 0) return -1;
            int count = in.read(buffer, offset, (int) Math.min(remaining, length));
            if (count > 0) remaining -= count;
            return count;
        }
    }
}
