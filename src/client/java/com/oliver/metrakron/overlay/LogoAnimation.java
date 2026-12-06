package com.oliver.metrakron.overlay;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/** Presentation clock and atlas geometry, shared by the independent and game displays. */
public final class LogoAnimation {
    public static final String RESOURCE = "/assets/metrakron/textures/gui/portorium_logo.png";
    public static final int FRAME_WIDTH = 512;
    public static final int FRAME_HEIGHT = 152;
    public static final int COLUMNS = 8;
    public static final int FRAMES = 174;
    public static final int ATLAS_WIDTH = COLUMNS * FRAME_WIDTH;
    public static final int ATLAS_HEIGHT = ((FRAMES + COLUMNS - 1) / COLUMNS) * FRAME_HEIGHT;
    public static final long FRAME_NANOS = 50_000_000L;
    private static final long START = System.nanoTime();

    private LogoAnimation() { }

    public static int frame(long nowNanos) {
        return (int) Math.floorMod(Math.floorDiv(nowNanos - START, FRAME_NANOS), FRAMES);
    }

    /**
     * Keeps Java2D conversion and acceleration caches bounded to one animation frame.
     * Drawing a source rectangle directly from the complete atlas can make Windows
     * Java2D convert all 53 MiB of decoded pixels, even though only one tile is visible.
     * Each panel owns one renderer and calls it only on its presentation thread.
     */
    public static final class DesktopRenderer {
        private final BufferedImage atlas;
        private final BufferedImage frameImage = new BufferedImage(
                FRAME_WIDTH, FRAME_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        private final int[] framePixels = ((DataBufferInt) frameImage.getRaster()
                .getDataBuffer()).getData();
        private int copiedFrame = -1;

        public DesktopRenderer(BufferedImage atlas) {
            if (atlas != null && (atlas.getWidth() != ATLAS_WIDTH
                    || atlas.getHeight() != ATLAS_HEIGHT)) {
                throw new IllegalArgumentException("Logo atlas dimensions do not match its frames");
            }
            this.atlas = atlas;
        }

        public void draw(Graphics2D graphics, int x, int y,
                         int width, int height, long nowNanos) {
            BufferedImage image = frameImage(nowNanos);
            if (image != null) {
                graphics.drawImage(image, x, y, width, height, null);
            }
        }

        BufferedImage frameImage(long nowNanos) {
            if (atlas == null) return null;
            int frame = frame(nowNanos);
            if (frame != copiedFrame) {
                int u = frame % COLUMNS * FRAME_WIDTH;
                int v = frame / COLUMNS * FRAME_HEIGHT;
                // Copy exact ARGB pixels without giving Java2D the full source atlas.
                // Accessing this independent buffer also prevents stale accelerated
                // image caches when the next animation frame replaces its contents.
                atlas.getRGB(u, v, FRAME_WIDTH, FRAME_HEIGHT,
                        framePixels, 0, FRAME_WIDTH);
                copiedFrame = frame;
            }
            return frameImage;
        }
    }
}
