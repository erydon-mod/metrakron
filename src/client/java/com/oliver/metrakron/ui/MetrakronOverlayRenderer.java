package com.oliver.metrakron.ui;

import com.oliver.metrakron.MetrakronClient;
import com.oliver.metrakron.overlay.AppearanceSettings;
import com.oliver.metrakron.overlay.CountdownBar;
import com.oliver.metrakron.overlay.LatestLogFeed;
import com.oliver.metrakron.overlay.LogLayout;
import com.oliver.metrakron.overlay.OverlayClock;
import com.oliver.metrakron.overlay.OverlayLayout;
import com.oliver.metrakron.overlay.StoneCrop;
import com.oliver.metrakron.timing.LoadSnapshot;
//? if >=26.1 {
/*import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.client.MinecraftClient;
//? if >=1.21.6 {
/*import net.minecraft.client.gl.RenderPipelines;
*///?} else if >=1.21.4 {
/*import net.minecraft.client.render.RenderLayer;
*///?}
//? if >=1.20
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
//?}

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public final class MetrakronOverlayRenderer {
    private static final String NERIUM_RESOURCE = "/assets/metrakron/textures/gui/nerium_panel.png";
    //? if >=26.1 {
    /*private static final Identifier NERIUM_TEXTURE = Identifier.fromNamespaceAndPath(
    *///?} else if >=1.21 {
    /*private static final Identifier NERIUM_TEXTURE = Identifier.of(
    *///?} else {
    private static final Identifier NERIUM_TEXTURE = new Identifier(
    //?}
            MetrakronClient.MOD_ID,
            "dynamic/nerium_panel"
    );
    private static final int TIMER = 0xFFFFC65A;
    private static final int DETAIL = 0xFFD7C8B2;
    private static final int MAX_INITIALIZATION_ATTEMPTS = 5;
    private static final long INITIALIZATION_RETRY_BASE_NANOS = 1_000_000_000L;
    private static boolean neriumTextureReady;
    private static boolean neriumFailureLogged;
    private static int initializationAttempts;
    private static long nextInitializationAttemptNanos;
    private static AppearanceSettings loadedAppearance;
    private static int stoneWidth = 1024, stoneHeight = 1024;
    private static LatestLogFeed.Snapshot displayedLogSnapshot;
    private static int displayedLogRows;
    private static int displayedLogWidth;
    private enum Header { PLAQUE, NAME, PREVIEW }
    private static AppearanceSettings displayedLogStyle;
    private static List<LogLayout.Row> displayedLogLines = List.of();

    private MetrakronOverlayRenderer() {
    }

    //? if >=26.1 {
    /*public static void draw(GuiGraphicsExtractor context, LoadSnapshot snapshot, LatestLogFeed.Snapshot logSnapshot) {
    *///?} else if >=1.20 {
    public static void draw(DrawContext context, LoadSnapshot snapshot, LatestLogFeed.Snapshot logSnapshot) {
    //?} else {
    /*public static void draw(LegacyDrawContext context, LoadSnapshot snapshot, LatestLogFeed.Snapshot logSnapshot) {
    *///?}
        if (!snapshot.active()) {
            return;
        }

        ensureInitialized();

        //? if >=26.1 {
        /*int screenWidth = context.guiWidth();
        int screenHeight = context.guiHeight();
        *///?} else {
        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();
        //?}
        if (screenWidth < 96 || screenHeight < OverlayLayout.CONTENT_HEIGHT + OverlayLayout.MARGIN * 2) {
            return;
        }

        AppearanceSettings style = AppearanceSettings.current();
        int availableHeight = screenHeight - OverlayLayout.MARGIN * 2;
        int logPadding = OverlayLayout.LOG_TOP_PADDING + OverlayLayout.LOG_BOTTOM_PADDING;
        int textPixels = style.logTextSize().pixels();
        int rowHeight = textPixels + 2;
        int logoHeight = LogLayout.logoHeight(rowHeight);
        int minimumLogHeight = logPadding + rowHeight;
        boolean branded = availableHeight >= OverlayLayout.PANEL_HEIGHT
                + (style.showLoadingLog() ? minimumLogHeight : 0);
        int timerHeight = branded ? OverlayLayout.PANEL_HEIGHT : OverlayLayout.CONTENT_HEIGHT;
        int logRows = style.showLoadingLog()
                ? Math.min(OverlayLayout.LOG_MAX_LINES,
                        Math.min(OverlayLayout.LOG_CONTENT_HEIGHT,
                                Math.max(0, availableHeight - timerHeight - logPadding)) / rowHeight)
                : 0;
        int preferredWidth = logRows > 0 ? OverlayLayout.LOG_PANEL_WIDTH : OverlayLayout.PANEL_WIDTH;
        int width = Math.min(preferredWidth, screenWidth - OverlayLayout.MARGIN * 2);
        int height = timerHeight + (logRows > 0 ? logPadding + logRows * rowHeight : 0);
        var bounds = style.position().place(screenWidth, screenHeight, width, height, OverlayLayout.MARGIN);
        long now = System.nanoTime();
        drawContent(context, snapshot, bounds.x(), bounds.y(), width, height, branded ? Header.PLAQUE : Header.NAME, now);
        if (logRows == 0) {
            displayedLogSnapshot = null;
            displayedLogLines = List.of();
            return;
        }

        int left = bounds.x() + OverlayLayout.LOG_INSET;
        int top = bounds.y() + timerHeight + OverlayLayout.LOG_TOP_PADDING;
        int logWidth = width - OverlayLayout.LOG_INSET * 2;
        int padding = OverlayLayout.LOG_BOX_PADDING;
        context.fill(left - padding, top - padding, left + logWidth + padding,
                top + logRows * rowHeight + padding, OverlayLayout.LOG_BACKGROUND);
        if (logSnapshot == null || !BitmapCinzelFont.isReady()) return;

        boolean logoAvailable = LogLogoTextures.retryFailed(now);
        float textScale = BitmapCinzelFont.logTextScale(textPixels, rowHeight);
        if (logSnapshot != displayedLogSnapshot || logRows != displayedLogRows || logWidth != displayedLogWidth
                || !style.equals(displayedLogStyle) || logoAvailable) {
            displayedLogSnapshot = logSnapshot;
            displayedLogRows = logRows;
            displayedLogWidth = logWidth;
            displayedLogStyle = style;
            displayedLogLines = LogLayout.rows(logSnapshot, logRows, logWidth, style.wrapLogLines(),
                    value -> BitmapCinzelFont.measureLogText(value, textScale),
                    logo -> LogLogoTextures.width(logo, logoHeight, now));
        }

        int rowTop = top;
        for (LogLayout.Row row : displayedLogLines) {
            int rowPixels = rowHeight * row.slots();
            int textTop = rowTop + (rowPixels - rowHeight) / 2;
            for (var run : row.runs()) {
                if (run.logo() != null) {
                    int runLeft = (int) Math.round(run.x());
                    int runRight = (int) Math.round(run.x() + run.width());
                    LogLogoTextures.draw(context, run.logo(), left + runLeft, rowTop, runRight - runLeft, logoHeight, now);
                } else {
                    BitmapCinzelFont.drawLogText(context, run.text(), left + (float) run.x(),
                            textTop, textScale, row.severity().argb());
                }
            }
            rowTop += rowPixels;
        }
    }

    //? if >=26.1 {
    /*public static void drawPreviewAt(GuiGraphicsExtractor context, LoadSnapshot snapshot, int x, int y, int width) {
    *///?} else if >=1.20 {
    public static void drawPreviewAt(DrawContext context, LoadSnapshot snapshot, int x, int y, int width) {
    //?} else {
    /*public static void drawPreviewAt(LegacyDrawContext context, LoadSnapshot snapshot, int x, int y, int width) {
    *///?}
        drawContent(context, snapshot, x, y, width, OverlayLayout.CONTENT_HEIGHT, Header.PREVIEW, 0L);
    }

    //? if >=26.1 {
    /*public static void drawFinishSwatch(GuiGraphicsExtractor context, int x, int y, int width, int height) {
    *///?} else if >=1.20 {
    public static void drawFinishSwatch(DrawContext context, int x, int y, int width, int height) {
    //?} else {
    /*public static void drawFinishSwatch(LegacyDrawContext context, int x, int y, int width, int height) {
    *///?}
        ensureInitialized();
        drawRecessedPanel(context, x, y, width, height);
    }

    //? if >=26.1 {
    /*private static void drawContent(GuiGraphicsExtractor context, LoadSnapshot snapshot, int x, int y, int width, int height, Header header, long now) {
    *///?} else if >=1.20 {
    private static void drawContent(DrawContext context, LoadSnapshot snapshot, int x, int y, int width, int height, Header header, long now) {
    //?} else {
    /*private static void drawContent(LegacyDrawContext context, LoadSnapshot snapshot, int x, int y, int width, int height, Header header, long now) {
    *///?}
        ensureInitialized();
        AppearanceSettings style = AppearanceSettings.current();
        drawRecessedPanel(context, x, y, width, height);
        if (header == Header.PLAQUE) {
            if (!PortoriumLogo.drawLoading(context, x + width / 2, y + 6, Math.min(148, width - 20), now)) {
                BitmapCinzelFont.drawCentered(context, "METRAKRON", x + width / 2, y + 15, width - 20,
                        .36F, 0, style.textColor(), true);
            }
            y += OverlayLayout.LOGO_HEADER_HEIGHT;
        }

        if (!BitmapCinzelFont.isReady()) {
            return;
        }

        int centerX = x + width / 2;
        int timerWidth = Math.min(width, OverlayLayout.PANEL_WIDTH);
        int timerLeft = centerX - timerWidth / 2;
        int textWidth = timerWidth - 20;
        boolean compact = header == Header.NAME;
        if (compact) {
            // Only the original heading area changes. Keep the timer, progress bar and log at their usual positions.
            BitmapCinzelFont.drawCentered(context, "METRAKRON", centerX, y + 3, textWidth,
                    .16F, 0, style.textColor(), true);
        }
        BitmapCinzelFont.drawCentered(
                context,
                OverlayCopy.heading(snapshot),
                centerX,
                y + (compact ? 13 : 9),
                textWidth,
                compact ? .19F : .22F,
                0.40F,
                style.textColor(),
                true
        );

        BitmapCinzelFont.drawTimerCentered(
                context,
                OverlayClock.displayedTime(snapshot.elapsedMillis(), snapshot.averageMillis()),
                centerX,
                y + 27,
                textWidth,
                0.48F,
                0.0F,
                style.accentColor(),
                true
        );

        BitmapCinzelFont.drawCentered(
                context,
                OverlayCopy.detail(snapshot),
                centerX,
                y + 62,
                textWidth,
                0.14F,
                0.20F,
                style.textColor(),
                true
        );
        CountdownBar.draw(context::fill, timerLeft + 12, y + 56, timerWidth - 24, snapshot.elapsedMillis(), snapshot.averageMillis(), style);
    }

    //? if >=26.1 {
    /*private static void drawRecessedPanel(GuiGraphicsExtractor context, int x, int y, int width, int height) {
    *///?} else if >=1.20 {
    private static void drawRecessedPanel(DrawContext context, int x, int y, int width, int height) {
    //?} else {
    /*private static void drawRecessedPanel(LegacyDrawContext context, int x, int y, int width, int height) {
    *///?}
        AppearanceSettings style = AppearanceSettings.current();
        int contentInset = 0;
        StoneCrop crop = StoneCrop.fit(stoneWidth, stoneHeight, width, height, style.stone());
        if (neriumTextureReady) {
            drawTexture(
                    context,
                    NERIUM_TEXTURE,
                    x + contentInset,
                    y + contentInset,
                    width - contentInset * 2,
                    height - contentInset * 2,
                    (float) crop.x(),
                    (float) crop.y(),
                    crop.width(),
                    crop.height(),
                    stoneWidth,
                    stoneHeight
            );
        } else {
            context.fill(
                    x + contentInset,
                    y + contentInset,
                    x + width - contentInset,
                    y + height - contentInset,
                    style.darkText() ? 0xFFF8F6F0 : 0xFF080807
            );
        }
        PortoriumSurfaces.loadingFrame(context, x, y, width, height, style);
    }

    //? if >=26.1 {
    /*private static boolean initializeNeriumTexture(Minecraft client) {
    *///?} else {
    private static boolean initializeNeriumTexture(MinecraftClient client) {
    //?}
        NativeImage image = null;
        //? if >=26.1 {
        /*DynamicTexture texture = null;
        *///?} else {
        NativeImageBackedTexture texture = null;
        //?}
        try (InputStream stream = MetrakronOverlayRenderer.class.getResourceAsStream(AppearanceSettings.current().stoneResource())) {
            if (stream == null) {
                throw new IOException("Missing bundled resource " + NERIUM_RESOURCE);
            }
            image = NativeImage.read(stream);
            stoneWidth = image.getWidth();
            stoneHeight = image.getHeight();
            //? if >=26.1 {
            /*texture = createTexture("ERYDON Metrakron nerium panel", image);
            *///?} else {
            texture = createTexture("ERYDON Metrakron nerium panel", image);
            //?}
            image = null;
            //? if <1.21.5
            texture.setFilter(true, false);
            //? if >=26.1 {
            /*client.getTextureManager().register(NERIUM_TEXTURE, texture);
            *///?} else {
            client.getTextureManager().registerTexture(NERIUM_TEXTURE, texture);
            //?}
            neriumTextureReady = true;
            texture = null;
            return true;
        } catch (IOException | RuntimeException exception) {
            if (!neriumFailureLogged) {
                neriumFailureLogged = true;
                MetrakronClient.LOGGER.error("Unable to load the early nerium texture", exception);
            }
            return false;
        } finally {
            if (texture != null) {
                texture.close();
            } else if (image != null) {
                image.close();
            }
        }
    }

    private static void ensureInitialized() {
        AppearanceSettings selected = AppearanceSettings.current();
        boolean stoneChanged = loadedAppearance == null || selected.stone() != loadedAppearance.stone();
        boolean fontChanged = loadedAppearance == null || selected.font() != loadedAppearance.font();
        if (stoneChanged || fontChanged) {
            loadedAppearance = selected;
            if (stoneChanged) neriumTextureReady = false;
            initializationAttempts = 0;
            nextInitializationAttemptNanos = 0;
        }
        if (BitmapCinzelFont.isReady() && neriumTextureReady && !fontChanged) {
            return;
        }
        long nowNanos = System.nanoTime();
        if (initializationAttempts >= MAX_INITIALIZATION_ATTEMPTS
                || nowNanos < nextInitializationAttemptNanos) {
            return;
        }
        initializationAttempts++;
        long retryDelay = INITIALIZATION_RETRY_BASE_NANOS
                << Math.min(initializationAttempts - 1, 3);
        nextInitializationAttemptNanos = nowNanos + retryDelay;

        //? if >=26.1 {
        /*Minecraft client = Minecraft.getInstance();
        *///?} else {
        MinecraftClient client = MinecraftClient.getInstance();
        //?}
        BitmapCinzelFont.initialize(client);
        if (!neriumTextureReady) {
            initializeNeriumTexture(client);
        }
    }

    //? if >=26.1 {
    /*private static DynamicTexture createTexture(String name, NativeImage image) {
        return new DynamicTexture(() -> name, image);
    }
    *///?} else {
    private static NativeImageBackedTexture createTexture(String name, NativeImage image) {
        //? if >=1.21.5 {
        /*return new NativeImageBackedTexture(() -> name, image);
        *///?} else {
        return new NativeImageBackedTexture(image);
        //?}
    }
    //?}

    //? if >=26.1 {
    /*private static void drawTexture(
            GuiGraphicsExtractor context,
    *///?} else if >=1.20 {
    private static void drawTexture(
            DrawContext context,
    //?} else {
    /*private static void drawTexture(
            LegacyDrawContext context,
    *///?}
            Identifier texture,
            int x,
            int y,
            int width,
            int height,
            float u,
            float v,
            int regionWidth,
            int regionHeight,
            int textureWidth,
            int textureHeight
    ) {
        //? if >=26.1 {
        /*context.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                u,
                v,
                width,
                height,
                regionWidth,
                regionHeight,
                textureWidth,
                textureHeight
        );
        *///?} else if >=1.21.6 {
        /*context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                u,
                v,
                width,
                height,
                regionWidth,
                regionHeight,
                textureWidth,
                textureHeight
        );
        *///?} else if >=1.21.4 {
        /*context.drawTexture(
                RenderLayer::getGuiTextured,
                texture,
                x,
                y,
                u,
                v,
                width,
                height,
                regionWidth,
                regionHeight,
                textureWidth,
                textureHeight
        );
        *///?} else {
        context.drawTexture(
                texture,
                x,
                y,
                width,
                height,
                u,
                v,
                regionWidth,
                regionHeight,
                textureWidth,
                textureHeight
        );
        //?}
    }
}
