package com.oliver.metrakron.overlay;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LogoAnimationDesktopRendererTest {
    @Test void everyBundledFrameUsesOneIndependentPixelExactBuffer() throws Exception {
        try (var stream = getClass().getResourceAsStream(LogoAnimation.RESOURCE)) {
            assertNotNull(stream);
            BufferedImage atlas = ImageIO.read(stream);
            var renderer = new LogoAnimation.DesktopRenderer(atlas);
            long now = System.nanoTime();
            long cycle = LogoAnimation.FRAMES * LogoAnimation.FRAME_NANOS;
            BufferedImage reusable = renderer.frameImage(now);
            assertEquals(LogoAnimation.FRAME_WIDTH, reusable.getWidth());
            assertEquals(LogoAnimation.FRAME_HEIGHT, reusable.getHeight());
            assertEquals(BufferedImage.TYPE_INT_ARGB, reusable.getType());
            assertNotSame(atlas.getRaster().getDataBuffer(), reusable.getRaster().getDataBuffer(),
                    "A subimage would keep Java2D connected to the complete source atlas");
            var pixelBuffer = (DataBufferInt) reusable.getRaster().getDataBuffer();
            assertEquals(LogoAnimation.FRAME_WIDTH * LogoAnimation.FRAME_HEIGHT,
                    pixelBuffer.getSize(), "The desktop conversion source must contain only one tile");

            for (int i = 0; i < LogoAnimation.FRAMES; i++) {
                long time = now + i * LogoAnimation.FRAME_NANOS;
                int frame = LogoAnimation.frame(time);
                BufferedImage actual = renderer.frameImage(time);
                assertSame(reusable, actual, "Animation must reuse the same small image");
                assertSame(pixelBuffer, actual.getRaster().getDataBuffer());
                int u = frame % LogoAnimation.COLUMNS * LogoAnimation.FRAME_WIDTH;
                int v = frame / LogoAnimation.COLUMNS * LogoAnimation.FRAME_HEIGHT;
                int[] expected = atlas.getRGB(u, v, LogoAnimation.FRAME_WIDTH,
                        LogoAnimation.FRAME_HEIGHT, null, 0, LogoAnimation.FRAME_WIDTH);
                assertArrayEquals(expected, pixelBuffer.getData(), "Frame " + frame);
                assertEquals(0, actual.getRGB(0, 0) >>> 24,
                        "Transparent margins must survive the frame copy");
                assertTrue((actual.getRGB(LogoAnimation.FRAME_WIDTH / 2,
                        LogoAnimation.FRAME_HEIGHT / 2) >>> 24) >= 200);
                assertSame(actual, renderer.frameImage(time + cycle));
                assertArrayEquals(expected, pixelBuffer.getData(), "Looped frame " + frame);
            }
        }
    }

    @Test void repeatedPaintsOfOneFrameDoNotCopyItsPixelsAgain() {
        BufferedImage atlas = new BufferedImage(LogoAnimation.ATLAS_WIDTH,
                LogoAnimation.ATLAS_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        var renderer = new LogoAnimation.DesktopRenderer(atlas);
        long time = System.nanoTime();
        int frame = LogoAnimation.frame(time);
        int u = frame % LogoAnimation.COLUMNS * LogoAnimation.FRAME_WIDTH;
        int v = frame / LogoAnimation.COLUMNS * LogoAnimation.FRAME_HEIGHT;
        atlas.setRGB(u, v, 0x12345678);
        BufferedImage image = renderer.frameImage(time);
        assertEquals(0x12345678, image.getRGB(0, 0));
        atlas.setRGB(u, v, 0x23456789);
        assertSame(image, renderer.frameImage(time));
        assertEquals(0x12345678, image.getRGB(0, 0), "One frame is copied only once");
        renderer.frameImage(time + LogoAnimation.FRAME_NANOS);
        assertSame(image, renderer.frameImage(time));
        assertEquals(0x23456789, image.getRGB(0, 0));
    }

    @Test void missingAtlasStillAllowsTheRestOfThePanelToRender() {
        var renderer = new LogoAnimation.DesktopRenderer(null);
        assertNull(renderer.frameImage(System.nanoTime()));
        BufferedImage target = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        var graphics = target.createGraphics();
        try {
            assertDoesNotThrow(() -> renderer.draw(graphics, 0, 0, 10, 10, System.nanoTime()));
        } finally {
            graphics.dispose();
        }
    }
}
