package com.oliver.metrakron.ui;

import com.oliver.metrakron.overlay.LogLogo;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
*///?} else {
//? if >=1.20
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
//?}

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Registers the small static marks using the same early texture path as the main loading logo. */
final class LogLogoTextures {
    private static final LogLogo[] LOGOS = LogLogo.values();
    private static final Map<LogLogo, Identifier> ready = new EnumMap<>(LogLogo.class);
    private static final int MAX_ATTEMPTS = 5;
    private static int attempts;
    private static long retryAt;

    private LogLogoTextures() {
    }

    static int initialize() {
        long now = System.nanoTime();
        if (ready.size() < LOGOS.length && attempts < MAX_ATTEMPTS && (attempts == 0 || now >= retryAt)) {
            attempts++;
            retryAt = now + 1_000_000_000L;
            for (LogLogo logo : LOGOS) {
                if (ready.containsKey(logo)) continue;
                Identifier id = PortoriumLogo.id("dynamic/loading_log/" + logo.name().toLowerCase(Locale.ROOT));
                if (PortoriumLogo.loadTexture(id, logo.resource())) ready.put(logo, id);
            }
        }
        return ready.size();
    }

    static double width(LogLogo logo, int height) {
        return ready.containsKey(logo) ? logo.widthForHeight(height) : 0;
    }

    static void draw(
            //? if >=26.1 {
            /*GuiGraphicsExtractor context,
            *///?} else if >=1.20 {
            DrawContext context,
            //?} else {
            /*LegacyDrawContext context,
            *///?}
            LogLogo logo, int x, int y, int width, int height
    ) {
        Identifier id = ready.get(logo);
        if (id == null || width <= 0) return;
        PortoriumSurfaces.texture(context, id, x, y, width, height, 0, 0,
                logo.imageWidth(), logo.imageHeight(), logo.imageWidth(), logo.imageHeight());
    }
}
