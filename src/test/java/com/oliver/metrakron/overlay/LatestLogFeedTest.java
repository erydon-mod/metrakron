package com.oliver.metrakron.overlay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LatestLogFeedTest {
    @TempDir Path directory;

    @Test void followsWritesAndReplacementsEvenWithIdenticalSizeAndTimestamp() throws Exception {
        Path log = directory.resolve("latest.log");
        try (var feed = new LatestLogFeed(log)) {
            feed.refresh();
            assertEquals(LatestLogFeed.State.WAITING, feed.snapshot().state());
            Files.writeString(log, "one\r\ntwo\r\n");
            feed.refresh();
            var first = feed.snapshot();
            assertEquals(List.of("one", "two"), texts(first));
            feed.refresh();
            assertSame(first, feed.snapshot());
            var stamp = Files.getLastModifiedTime(log);
            Files.writeString(log, "red\r\nsix\r\n");
            Files.setLastModifiedTime(log, stamp);
            feed.refresh();
            assertEquals(List.of("red", "six"), texts(feed.snapshot()));
            Path replacement = Files.writeString(directory.resolve("new.log"), "fresh\n");
            Files.move(replacement, log, StandardCopyOption.REPLACE_EXISTING);
            feed.refresh();
            assertEquals(List.of("fresh"), texts(feed.snapshot()));
            Files.delete(log);
            Files.createDirectory(log);
            feed.refresh();
            assertEquals(LatestLogFeed.State.UNAVAILABLE, feed.snapshot().state());
            Files.delete(log);
            Files.createFile(log);
            feed.refresh();
            assertEquals(LatestLogFeed.State.READY, feed.snapshot().state());
            assertTrue(texts(feed.snapshot()).isEmpty());
        }
    }

    @Test void splitUtf8AndUnfinishedMessagesAppearWithoutDuplicates() throws Exception {
        Path log = directory.resolve("latest.log");
        byte[] encoded = "日".getBytes(StandardCharsets.UTF_8);
        try (var feed = new LatestLogFeed(log)) {
            Files.writeString(log, "start\r\nmod says ");
            Files.write(log, new byte[]{encoded[0], encoded[1]}, StandardOpenOption.APPEND);
            feed.refresh();
            assertEquals(List.of("start", "mod says "), texts(feed.snapshot()));
            Files.write(log, new byte[]{encoded[2], '\r'}, StandardOpenOption.APPEND);
            feed.refresh();
            assertEquals(List.of("start", "mod says 日"), texts(feed.snapshot()));
            Files.writeString(log, "\n\tstack frame\n\nend", StandardOpenOption.APPEND);
            feed.refresh();
            assertEquals(List.of("start", "mod says 日", "\tstack frame", "end"), texts(feed.snapshot()));
        }
    }

    @Test void boundsLargeFilesAndHugeLinesAndPreservesCompleteBoundaryLines() throws Exception {
        Path log = directory.resolve("latest.log");
        try (var feed = new LatestLogFeed(log)) {
            String fullWindow = "first\n" + "x".repeat(LatestLogFeed.MAX_BYTES - 11) + "\nend\n";
            Files.writeString(log, "old\n" + fullWindow);
            feed.refresh();
            assertEquals("first", texts(feed.snapshot()).get(0));
            assertEquals("end", texts(feed.snapshot()).get(2));
            assertEquals(LatestLogFeed.MAX_LINE_CHARS, texts(feed.snapshot()).get(1).length());
            assertTrue(texts(feed.snapshot()).get(1).contains("…"));
            Files.writeString(log, "older\n\n  \n".repeat(2 * LatestLogFeed.MAX_LINES) + "last");
            feed.refresh();
            assertEquals(LatestLogFeed.MAX_LINES, texts(feed.snapshot()).size());
            assertEquals("last", texts(feed.snapshot()).get(LatestLogFeed.MAX_LINES - 1));
            Files.writeString(log, "日".repeat(LatestLogFeed.MAX_BYTES) + "last");
            feed.refresh();
            String tail = texts(feed.snapshot()).get(0);
            assertTrue(tail.startsWith("…"));
            assertTrue(tail.endsWith("last"));
            assertFalse(tail.contains("�"));
        }
    }

    @Test void keepsRecentErrorsAboveTheLiveTailAcrossLargeBurstsAndNewViews() throws Exception {
        Path log = directory.resolve("latest.log");
        String header = "[09:47:16] [Render thread/ERROR]: failure ";
        Files.writeString(log, header + "1\n\tstack frame\n");
        try (var feed = new LatestLogFeed(log)) {
            feed.refresh();
            assertEquals(List.of(header + "1"), texts(feed.snapshot()));
            for (int i = 2; i <= 7; i++) {
                Files.writeString(log, header + i + "\n", StandardOpenOption.APPEND);
            }
            String info = "[09:47:17] [Worker-Main-2/INFO]: Loading error textures\n";
            String warn = "[09:47:18] [Render thread/WARN]: Slow model\n";
            Files.writeString(log, info.repeat(3000) + warn + "\tmodel details\n" + info,
                    StandardOpenOption.APPEND);
            feed.refresh();
            assertEquals(List.of(header + "3", header + "4", header + "5", header + "6", header + "7"),
                    texts(feed.snapshot()).subList(0, 5));
            var compact = feed.snapshot().displayLines(4);
            assertEquals(List.of(LogSeverity.ERROR, LogSeverity.WARN, LogSeverity.WARN, LogSeverity.NORMAL),
                    compact.stream().map(LoadingLogLine::severity).toList());
        }
        try (var reopened = new LatestLogFeed(log)) {
            reopened.refresh();
            assertEquals(header + "3", texts(reopened.snapshot()).get(0));
            Files.writeString(log, "[09:48:00] [main/INFO]: New session\n");
            reopened.refresh();
            assertTrue(reopened.snapshot().errors().isEmpty());
        }
    }

    private static List<String> texts(LatestLogFeed.Snapshot snapshot) {
        return snapshot.displayLines(LatestLogFeed.MAX_LINES).stream().map(LoadingLogLine::text).toList();
    }
}
