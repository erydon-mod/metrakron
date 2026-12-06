package com.oliver.metrakron.ui;

import com.oliver.metrakron.MetrakronClient;
import com.oliver.metrakron.overlay.LogExport;
import com.oliver.metrakron.overlay.LogExport.Selection;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

//? if >=26.1 {
/*import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
*///?} else {
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
//? if >=1.20 {
import net.minecraft.client.gui.DrawContext;
//?} else {
/*import net.minecraft.client.util.math.MatrixStack;
*///?}
//? if <1.19 {
/*import net.minecraft.text.TranslatableText;
*///?}
//?}

final class LogExportScreen extends Screen {
    private static final int MAX_WIDTH = 284;
    private static final int CONTENT_HEIGHT = 138;
    private static final int LINE_HEIGHT = 10;

    private final Screen parent;
    private final boolean silver;
    private final List<Control> controls = new ArrayList<>();
    private final List<Runnable> refreshButtons = new ArrayList<>();
    private CompletableFuture<ExportResult> pending;
    private String status = "source";
    private String relativeFile;
    private int left;
    private int top;
    private int contentWidth;

    private record ExportResult(String relativeFile, boolean empty) {}
    private record Control(int x, int y, int width, BooleanSupplier focused, Supplier<String> text) {}

    LogExportScreen(Screen parent, boolean silver) {
        super(label("title"));
        this.parent = parent;
        this.silver = silver;
    }

    @Override protected void init() {
        refreshButtons.clear();
        controls.clear();
        contentWidth = Math.max(1, Math.min(MAX_WIDTH, width - 24));
        left = (width - contentWidth) / 2;
        top = Math.max(4, (height - CONTENT_HEIGHT) / 2);
        int firstWidth = (contentWidth - 6) / 2;
        int secondX = left + firstWidth + 6;
        int secondWidth = contentWidth - firstWidth - 6;
        button(left, top + 24, firstWidth, "warnings", () -> export(Selection.WARNINGS));
        button(secondX, top + 24, secondWidth, "errors", () -> export(Selection.ERRORS));
        button(left, top + 48, firstWidth, "both", () -> export(Selection.BOTH));
        button(secondX, top + 48, secondWidth, "back", this::leave);
        refreshButtons.forEach(Runnable::run);
    }

    private void button(int x, int y, int width, String key, Runnable action) {
        //? if >=26.1 {
        /*var widget = addRenderableWidget(Button.builder(label(key), b -> action.run())
                .bounds(x, y, width, 20).build());
        *///?} else if >=1.19.3 {
        var widget = addDrawableChild(ButtonWidget.builder(label(key), b -> action.run())
                .dimensions(x, y, width, 20).build());
        //?} else {
        /*var widget = addDrawableChild(new ButtonWidget(x, y, width, 20, label(key), b -> action.run()));
        *///?}
        refreshButtons.add(() -> widget.active = pending == null);
        controls.add(new Control(x, y, width, widget::isFocused, () -> widget.getMessage().getString()));
    }

    private void export(Selection selection) {
        if (pending != null) return;
        var gameDir = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
        pending = CompletableFuture.supplyAsync(() -> {
            try {
                var file = LogExport.write(gameDir, selection);
                return new ExportResult(gameDir.relativize(file.toAbsolutePath().normalize())
                        .toString().replace('\\', '/'), Files.size(file) == 0);
            } catch (IOException failure) {
                throw new CompletionException(failure);
            }
        });
        status = "writing";
        relativeFile = null;
        refreshButtons.forEach(Runnable::run);
    }

    @Override public void tick() {
        super.tick();
        if (pending == null || !pending.isDone()) return;
        try {
            var result = pending.join();
            status = result.empty() ? "empty" : "saved";
            relativeFile = result.relativeFile();
        } catch (CompletionException failure) {
            var cause = failure.getCause();
            status = cause instanceof NoSuchFileException ? "source_missing" : "failed";
            MetrakronClient.LOGGER.warn("Unable to export the Metrakron loading log", cause);
        }
        pending = null;
        refreshButtons.forEach(Runnable::run);
    }

    //? if >=26.1 {
    /*private static Component label(String key, Object... args) {
        return Component.translatable("metrakron.log_export." + key, args);
    }
    *///?} else {
    private static Text label(String key, Object... args) {
        //? if >=1.19 {
        return Text.translatable("metrakron.log_export." + key, args);
        //?} else {
        /*return new TranslatableText("metrakron.log_export." + key, args);
        *///?}
    }
    //?}

    //? if >=26.1 {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
    *///?} else if >=1.20 {
    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
    //?} else {
    /*@Override public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        LegacyDrawContext context = new LegacyDrawContext(matrices);
    *///?}
        context.fill(0, 0, width, height, 0xFF101011);
        PortoriumSurfaces.panel(context, left - 8, top, contentWidth + 16, CONTENT_HEIGHT, silver);
        //? if >=26.1 {
        /*BitmapCinzelFont.initialize(minecraft);
        *///?} else {
        BitmapCinzelFont.initialize(client);
        //?}
        BitmapCinzelFont.drawMenuLabel(context, title.getString(), width / 2, top + 13,
                contentWidth, 14, .23F, 0xFF1F1F1F);
        // Native buttons handle focus, narration and input. Draw only their branded presentation.
        for (Control control : controls) {
            boolean hovered = mouseX >= control.x && mouseX < control.x + control.width
                    && mouseY >= control.y && mouseY < control.y + 20;
            PortoriumSurfaces.menuButton(context, control.x, control.y, control.width,
                    control.text.get(), hovered || control.focused.getAsBoolean(), pending == null, silver);
        }
        var result = relativeFile == null ? label(status) : label(status, relativeFile);
        int y = top + 80;
        //? if >=26.1 {
        /*for (var line : font.split(result, contentWidth)) {
            context.text(font, line, left, y, 0xFF28221A, false);
        *///?} else if >=1.20 {
        for (var line : textRenderer.wrapLines(result, contentWidth)) {
            context.drawText(textRenderer, line, left, y, 0xFF28221A, false);
        //?} else {
        /*for (var line : textRenderer.wrapLines(result, contentWidth)) {
            textRenderer.draw(matrices, line, left, y, 0xFF28221A);
        *///?}
            y += LINE_HEIGHT;
        }
    }

    //? if >=26.1 {
    /*@Override public void onClose() { leave(); }
    *///?} else {
    @Override public void close() { leave(); }
    //?}

    private void leave() {
        if (pending != null) return;
        //? if >=26.2 {
        /*minecraft.gui.setScreen(parent);
        *///?} else if >=26.1 {
        /*minecraft.setScreen(parent);
        *///?} else {
        client.setScreen(parent);
        //?}
    }
}
