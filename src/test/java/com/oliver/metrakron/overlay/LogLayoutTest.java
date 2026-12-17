package com.oliver.metrakron.overlay;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class LogLayoutTest {
    @Test void drawsFullNameArtworkForRecognisedTokensAndLeavesOtherTextReadable() {
        String message = "🪴 [WARN] ERYDON Daedalon.jar themelios:tile Lithotheca/Lithotecha metrakron Botanikos";
        var rows = layout(message, 180, true);
        assertEquals(1, rows.size());
        assertEquals(message, text(rows.get(0)));
        assertEquals(List.of(LogLogo.ERYDON, LogLogo.DAEDALON, LogLogo.THEMELIOS,
                        LogLogo.LITHOTHECA, LogLogo.LITHOTHECA, LogLogo.METRAKRON, LogLogo.BOTANIKOS),
                rows.get(0).runs().stream().filter(run -> run.logo() != null).map(LogLayout.Run::logo).toList());
        assertEquals(LogSeverity.WARN, rows.get(0).severity());
    }

    @Test void bothDisplaysSelectTheSameFrameWithoutCopyingTheWholeSheet() throws IOException {
        long now = System.nanoTime();
        int decodedPixels = 0;
        for (LogLogo logo : LogLogo.values()) {
            try (var stream = LogLogo.class.getResourceAsStream(logo.resource())) {
                assertNotNull(stream, logo.resource());
                var image = ImageIO.read(stream);
                assertEquals(logo.atlasWidth(), image.getWidth());
                assertEquals(logo.atlasHeight(), image.getHeight());
                decodedPixels += image.getWidth() * image.getHeight();
                var renderer = LogoAnimation.DesktopRenderer.forLog(image, logo);
                assertNotNull(renderer);
                var reusable = renderer.frameImage(now);
                assertEquals(LogLogo.FRAME_WIDTH, reusable.getWidth());
                assertEquals(logo.frameHeight(), reusable.getHeight());
                assertNotSame(image.getRaster().getDataBuffer(), reusable.getRaster().getDataBuffer());
                int[] actual = ((java.awt.image.DataBufferInt) reusable.getRaster().getDataBuffer()).getData();
                int[] expected = new int[LogLogo.FRAME_WIDTH * logo.frameHeight()];
                int first = logo.frame(now);
                for (int i = 0; i < logo.frames(); i++) {
                    long time = now + i * 50_000_000L;
                    int frame = logo.frame(time);
                    assertEquals((first + i) % logo.frames(), frame);
                    assertSame(reusable, renderer.frameImage(time));
                    image.getRGB(logo.frameX(frame), logo.frameY(frame), LogLogo.FRAME_WIDTH,
                            logo.frameHeight(), expected, 0, LogLogo.FRAME_WIDTH);
                    assertArrayEquals(expected, actual, logo + " frame " + frame);
                }
                assertEquals(first, logo.frame(now + logo.frames() * 50_000_000L));
                // Two occurrences of one product in the same paint must share the copied pixels.
                var current = renderer.frameImage(now);
                int pixel = current.getRGB(0, 0);
                image.setRGB(logo.frameX(first), logo.frameY(first), ~pixel);
                assertEquals(pixel, renderer.frameImage(now).getRGB(0, 0));
            }
        }
        assertTrue(decodedPixels * 4L < 11 * 1024 * 1024, "Keep all six log sheets below 11 MiB decoded");
    }

    @Test void layoutKeepsOriginalProportionsAndFallsBackWhenTheArtworkDoesNotFit() {
        int[] heights = {53, 46, 44, 40, 38, 35};
        for (LogLogo logo : LogLogo.values()) {
            for (int height : new int[]{17, 19, 23}) {
                assertEquals(height * 128.0 / heights[logo.ordinal()], logo.widthForHeight(height));
            }
            assertNull(LogoAnimation.DesktopRenderer.forLog(null, logo));
            assertNull(LogoAnimation.DesktopRenderer.forLog(new java.awt.image.BufferedImage(1, 1,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB), logo));
            var row = LogLayout.rows(snapshot(logo.name()), 2, 20, true, String::length,
                    token -> token.widthForHeight(17)).get(0);
            assertEquals(logo.name(), text(row));
            assertEquals(1, row.slots());
        }
    }

    @Test void ignoresEmbeddedNamesAndFallsBackToTextForUnavailableArt() {
        String message = "preerydon daedalonium themelios12 botanikosaurus";
        var row = layout(message, 120, true).get(0);
        assertEquals(1, row.runs().size());
        assertNull(row.runs().get(0).logo());
        var fallback = LogLayout.rows(snapshot("ERYDON:stone"), 5, 80, true, String::length, logo -> 0);
        assertEquals("ERYDON:stone", text(fallback.get(0)));
        assertNull(fallback.get(0).runs().get(0).logo());
    }

    @Test void keepsLogosWholeAndWrapsWordsAndLongIdsWithinTheBox() {
        var rows = layout("Models loaded ERYDON:abcdefghijklmnop", 13, true);
        assertEquals("Models loaded", text(rows.get(0)));
        assertEquals(LogLogo.ERYDON, rows.get(1).runs().get(0).logo());
        assertEquals("Models loadedERYDON:abcdefghijklmnop",
                rows.stream().map(LogLayoutTest::text).collect(Collectors.joining()));
        for (var row : rows) {
            for (var run : row.runs()) {
                assertTrue(run.x() >= 0 && run.x() + run.width() <= 13);
            }
        }
    }

    @Test void truncationAndWrappingRespectCodePointBoundariesAndMarkOmissions() {
        assertEquals("a🪴...", text(layout("a🪴bcdef", 5, false).get(0)));
        assertEquals(List.of("a🪴", "bc", "de", "f"),
                layout("a🪴bcdef", 2, true).stream().map(LogLayoutTest::text).toList());
        assertEquals("ok", text(layout("ok", 2, false).get(0)));
        assertEquals("ok", text(layout("okay", 2, false).get(0)));
        assertTrue(layout("text", 0, true).isEmpty());
    }

    @Test void sharesSpaceBetweenPinnedErrorsAndTheMostRecentWrappedOutput() {
        var snapshot = new LatestLogFeed.Snapshot(LatestLogFeed.State.READY,
                List.of(new LoadingLogLine("old", LogSeverity.NORMAL),
                        new LoadingLogLine("abcdefghijklmno", LogSeverity.WARN)),
                List.of(new LoadingLogLine("error 1", LogSeverity.ERROR),
                        new LoadingLogLine("error 2", LogSeverity.ERROR)));
        var rows = LogLayout.rows(snapshot, 4, 5, true, String::length, logo -> 3);
        assertEquals(List.of("er...", "abcde", "fghij", "klmno"),
                rows.stream().map(LogLayoutTest::text).toList());
        assertEquals(LogSeverity.ERROR, rows.get(0).severity());
        assertEquals(LogSeverity.WARN, rows.get(3).severity());
    }

    @Test void allowsExtraHeightOnlyWhereNeededAndProtectsTheNewestMessage() {
        var snapshot = new LatestLogFeed.Snapshot(LatestLogFeed.State.READY,
                List.of(new LoadingLogLine("old", LogSeverity.NORMAL),
                        new LoadingLogLine("Daedalon Themelios", LogSeverity.WARN)),
                List.of(new LoadingLogLine("ERYDON", LogSeverity.ERROR)));
        var rows = LogLayout.rows(snapshot, 4, 32, true, String::length, logo -> 7);
        assertEquals(List.of("ERYDON", "Daedalon Themelios"), rows.stream().map(LogLayoutTest::text).toList());
        assertEquals(List.of(2, 2), rows.stream().map(LogLayout.Row::slots).toList());
        assertEquals(1, layout("plain", 20, true).get(0).slots());
        for (int height = 1; height <= 20; height++) {
            rows = LogLayout.rows(snapshot, height, 32, true, String::length, logo -> 7);
            assertTrue(rows.stream().mapToInt(LogLayout.Row::slots).sum() <= height);
            assertEquals("ERYDON", text(rows.get(0)));
            if (height > 1) assertEquals("Daedalon Themelios", text(rows.get(rows.size() - 1)));
        }
    }

    private static LatestLogFeed.Snapshot snapshot(String message) {
        return new LatestLogFeed.Snapshot(LatestLogFeed.State.READY,
                List.of(new LoadingLogLine(message, LogSeverity.WARN)), List.of());
    }

    private static List<LogLayout.Row> layout(String message, int width, boolean wrap) {
        return LogLayout.rows(snapshot(message), 20, width, wrap,
                text -> text.codePointCount(0, text.length()), logo -> 7);
    }

    private static String text(LogLayout.Row row) {
        return row.runs().stream().map(LogLayout.Run::text).collect(Collectors.joining());
    }
}
