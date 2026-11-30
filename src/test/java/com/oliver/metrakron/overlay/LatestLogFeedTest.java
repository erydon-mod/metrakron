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
            assertEquals(List.of("one", "two"), first.lines());
            feed.refresh();
            assertSame(first, feed.snapshot());
            var stamp = Files.getLastModifiedTime(log);
            Files.writeString(log, "red\r\nsix\r\n");
            Files.setLastModifiedTime(log, stamp);
            feed.refresh();
            assertEquals(List.of("red", "six"), feed.snapshot().lines());
            Path replacement = Files.writeString(directory.resolve("new.log"), "fresh\n");
            Files.move(replacement, log, StandardCopyOption.REPLACE_EXISTING);
            feed.refresh();
            assertEquals(List.of("fresh"), feed.snapshot().lines());
            Files.delete(log);
            Files.createDirectory(log);
            feed.refresh();
            assertEquals(LatestLogFeed.State.UNAVAILABLE, feed.snapshot().state());
            Files.delete(log);
            Files.createFile(log);
            feed.refresh();
            assertEquals(LatestLogFeed.State.READY, feed.snapshot().state());
            assertTrue(feed.snapshot().lines().isEmpty());
        }
    }

    @Test void splitUtf8AndUnfinishedMessagesAppearWithoutDuplicates() throws Exception {
        Path log = directory.resolve("latest.log");
        byte[] encoded = "日".getBytes(StandardCharsets.UTF_8);
        try (var feed = new LatestLogFeed(log)) {
            Files.writeString(log, "start\r\nmod says ");
            Files.write(log, new byte[]{encoded[0], encoded[1]}, StandardOpenOption.APPEND);
            feed.refresh();
            assertEquals(List.of("start", "mod says "), feed.snapshot().lines());
            Files.write(log, new byte[]{encoded[2], '\r'}, StandardOpenOption.APPEND);
            feed.refresh();
            assertEquals(List.of("start", "mod says 日"), feed.snapshot().lines());
            Files.writeString(log, "\n\tstack frame\n\nend", StandardOpenOption.APPEND);
            feed.refresh();
            assertEquals(List.of("start", "mod says 日", "\tstack frame", "end"), feed.snapshot().lines());
        }
    }

    @Test void boundsLargeFilesAndHugeLinesAndPreservesCompleteBoundaryLines() throws Exception {
        Path log = directory.resolve("latest.log");
        try (var feed = new LatestLogFeed(log)) {
            String fullWindow = "first\n" + "x".repeat(LatestLogFeed.MAX_BYTES - 11) + "\nend\n";
            Files.writeString(log, "old\n" + fullWindow);
            feed.refresh();
            assertEquals("first", feed.snapshot().lines().get(0));
            assertEquals("end", feed.snapshot().lines().get(2));
            assertEquals(LatestLogFeed.MAX_LINE_CHARS, feed.snapshot().lines().get(1).length());
            assertTrue(feed.snapshot().lines().get(1).contains("…"));
            Files.writeString(log, "older\n\n  \n".repeat(2 * LatestLogFeed.MAX_LINES) + "last");
            feed.refresh();
            assertEquals(LatestLogFeed.MAX_LINES, feed.snapshot().lines().size());
            assertEquals("last", feed.snapshot().lines().get(LatestLogFeed.MAX_LINES - 1));
            Files.writeString(log, "日".repeat(LatestLogFeed.MAX_BYTES) + "last");
            feed.refresh();
            String tail = feed.snapshot().lines().get(0);
            assertTrue(tail.startsWith("…"));
            assertTrue(tail.endsWith("last"));
            assertFalse(tail.contains("�"));
        }
    }
}
