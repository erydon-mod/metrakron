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

/** Upload only the bundled sheets requested by a measured log line. */
final class LogLogoTextures {
    private static final Map<LogLogo, LogLogoTextures> requested = new EnumMap<>(LogLogo.class);
    private static final int MAX_ATTEMPTS = 5;
    private final LogLogo logo;
    private final Identifier id;
    private boolean ready;
    private int attempts;
    private long retryAt;

    private LogLogoTextures(LogLogo logo) {
        this.logo = logo;
        id = PortoriumLogo.id("dynamic/loading_log/" + logo.name().toLowerCase(Locale.ROOT));
    }

    private void load(long now) {
        attempts++;
        retryAt = now + 1_000_000_000L;
        ready = PortoriumLogo.loadTexture(id, logo.resource(), logo.atlasWidth(), logo.atlasHeight());
    }

    static boolean retryFailed(long now) {
        boolean changed = false;
        for (var sheet : requested.values()) {
            if (!sheet.ready && sheet.attempts < MAX_ATTEMPTS && now >= sheet.retryAt) {
                sheet.load(now);
                changed |= sheet.ready;
            }
        }
        return changed;
    }

    static double width(LogLogo logo, int height, long now) {
        var sheet = requested.computeIfAbsent(logo, LogLogoTextures::new);
        if (sheet.attempts == 0) sheet.load(now);
        return sheet.ready ? logo.widthForHeight(height) : 0;
    }

    static void draw(
            //? if >=26.1 {
            /*GuiGraphicsExtractor context,
            *///?} else if >=1.20 {
            DrawContext context,
            //?} else {
            /*LegacyDrawContext context,
            *///?}
            LogLogo logo, int x, int y, int width, int height, long now
    ) {
        var sheet = requested.get(logo);
        if (sheet == null || !sheet.ready || width <= 0) return;
        int frame = logo.frame(now);
        PortoriumSurfaces.texture(context, sheet.id, x, y, width, height,
                logo.frameX(frame), logo.frameY(frame), LogLogo.FRAME_WIDTH, logo.frameHeight(),
                logo.atlasWidth(), logo.atlasHeight());
    }
}
