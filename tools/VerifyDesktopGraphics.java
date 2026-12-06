import com.oliver.metrakron.overlay.OverlayState;
import java.awt.GraphicsEnvironment;
import java.awt.Transparency;
import java.awt.image.VolatileImage;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/** Exercises the desktop graphics pipeline and helper heap without creating a window. */
public class VerifyDesktopGraphics {
    public static void main(String[] args) {
        try {
            verify(args.length == 1 && args[0].equals("--require-accelerated"));
            System.exit(0);
        } catch (Throwable failure) {
            failure.printStackTrace();
            System.exit(1);
        }
    }

    private static void verify(boolean requireAccelerated) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("A desktop graphics session is required; no window will be opened");
        }
        var configuration = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration();
        var surface = configuration.createCompatibleVolatileImage(864, 576, Transparency.TRANSLUCENT);
        try {
            surface.validate(configuration);
            boolean accelerated = surface.getCapabilities().isAccelerated();
            System.out.println("Desktop surface accelerated=" + accelerated + ", Java="
                    + System.getProperty("java.version") + ", heap ceiling="
                    + Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MiB");
            if (requireAccelerated && !accelerated) {
                throw new AssertionError("An accelerated graphics surface is required for this check");
            }

            var panelClass = Class.forName("com.oliver.metrakron.overlay.DesktopOverlayMain$OverlayPanel");
            var constructor = panelClass.getDeclaredConstructor();
            constructor.setAccessible(true);
            var apply = panelClass.getDeclaredMethod("apply", OverlayState.class, long.class);
            apply.setAccessible(true);
            JComponent[] panel = new JComponent[1];
            SwingUtilities.invokeAndWait(() -> {
                try {
                    panel[0] = (JComponent) constructor.newInstance();
                    panel[0].setSize(864, 576);
                    apply.invoke(panel[0], new OverlayState(2, "graphics-test", 1, 1, true, 1,
                            12_000, 344_171L, "WORLD READY IN", "RELEARNING LOAD TIME",
                            "QUICK PLAY · MODELS · TEXTURES · FONTS", 0, 0, 864, 576), System.nanoTime());
                } catch (ReflectiveOperationException failure) {
                    throw new RuntimeException(failure);
                }
            });

            // Run for at least two 8.7-second loops. Unit tests check every tile's pixels;
            // this probe checks repeated desktop paints under the real heap ceiling.
            for (int frame = 0; frame < 360; frame++) {
                SwingUtilities.invokeAndWait(() -> {
                    int retries = 0;
                    do {
                        if (++retries > 10) {
                            throw new AssertionError("Desktop graphics surface keeps losing its contents");
                        }
                        if (surface.validate(configuration) == VolatileImage.IMAGE_INCOMPATIBLE) {
                            throw new AssertionError("Desktop graphics surface became incompatible");
                        }
                        var graphics = surface.createGraphics();
                        try {
                            panel[0].paint(graphics);
                        } finally {
                            graphics.dispose();
                        }
                    } while (surface.contentsLost());
                });
                Thread.sleep(50);
            }
            long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
            System.out.println("Verified 360 actual overlay paints without a window; used heap="
                    + used / (1024 * 1024) + " MiB, accelerated=" + accelerated);
        } finally {
            surface.flush();
        }
    }
}
