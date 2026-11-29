package com.oliver.metrakron.ui;

import net.fabricmc.loader.api.FabricLoader;
import java.util.ArrayList;
import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
*///?} else {
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.text.OrderedText;
//? if >=1.20 {
import net.minecraft.client.gui.DrawContext;
//?} else {
/*import net.minecraft.client.util.math.MatrixStack;
*///?}
//? if <1.19 {
/*import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;
*///?}
//?}

/** A live view of the same local latest.log that Minecraft and its mods write. */
final class LiveLogScreen extends Screen {
    private static final int MARGIN = 8;
    private static final int FIRST_ROW_Y = 26;
    private static final int LINE_HEIGHT = 10;
    private final Screen parent;
    private LatestLogFeed feed;
    private LatestLogFeed.Snapshot displayed;
    private boolean following = true;
    private int wrappedWidth = -1;
    private int firstRow;
    //? if >=26.1 {
    /*private final List<FormattedCharSequence> rows = new ArrayList<>();
    private Button older, newer, follow;
    *///?} else {
    private final List<OrderedText> rows = new ArrayList<>();
    private ButtonWidget older, newer, follow;
    //?}

    LiveLogScreen(Screen parent) {
        super(label("title"));
        this.parent = parent;
    }

    @Override protected void init() {
        if (feed == null) {
            feed = new LatestLogFeed(FabricLoader.getInstance().getGameDir().resolve("logs/latest.log"));
            feed.start();
        }
        int columns = width < 288 ? 2 : 4;
        int buttonWidth = (width - MARGIN * 2 - (columns - 1) * 4) / columns;
        int nextX = MARGIN + buttonWidth + 4;
        int y = footerY();
        older = button(MARGIN, y, buttonWidth, "older", () -> move(-pageSize()));
        newer = button(nextX, y, buttonWidth, "newer", () -> move(pageSize()));
        int followX = columns == 2 ? MARGIN : nextX + buttonWidth + 4;
        int bottomY = columns == 2 ? y + 24 : y;
        follow = button(followX, bottomY, buttonWidth, "pause", () -> {
            following = !following;
            updateView();
        });
        button(followX + buttonWidth + 4, bottomY, buttonWidth, "back", this::leave);
        updateView();
    }

    //? if >=26.1 {
    /*private Button button(int x, int y, int w, String key, Runnable action) {
        return addRenderableWidget(Button.builder(label(key), b -> action.run()).bounds(x, y, w, 20).build());
    }
    *///?} else {
    private ButtonWidget button(int x, int y, int w, String key, Runnable action) {
        //? if >=1.19.3 {
        return addDrawableChild(ButtonWidget.builder(label(key), b -> action.run()).dimensions(x, y, w, 20).build());
        //?} else {
        /*return addDrawableChild(new ButtonWidget(x, y, w, 20, label(key), b -> action.run()));
        *///?}
    }
    //?}

    private int footerY() { return height - (width < 288 ? 50 : 26); }
    private int pageSize() { return Math.max(1, (footerY() - FIRST_ROW_Y - 4) / LINE_HEIGHT); }
    private int lastPage() { return Math.max(0, rows.size() - pageSize()); }

    private boolean move(int amount) {
        int next = Math.max(0, Math.min(lastPage(), firstRow + amount));
        if (next == firstRow) return false;
        following = false;
        firstRow = next;
        updateView();
        return true;
    }

    //? if >=1.20.2 {
    /*@Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        return move((int) -Math.signum(vertical) * 3) || super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }
    *///?} else {
    @Override public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return move((int) -Math.signum(amount) * 3) || super.mouseScrolled(mouseX, mouseY, amount);
    }
    //?}

    @Override public void tick() {
        super.tick();
        updateView();
    }

    private void updateView() {
        var snapshot = following || displayed == null ? feed.snapshot() : displayed;
        int available = Math.max(1, width - MARGIN * 2);
        if (snapshot != displayed || wrappedWidth != available) {
            displayed = snapshot;
            wrappedWidth = available;
            rows.clear();
            if (snapshot.lines().isEmpty()) {
                String hint = switch (snapshot.state()) {
                    case WAITING -> "waiting";
                    case UNAVAILABLE -> "unavailable";
                    case READY -> "empty";
                };
                wrap(label(hint));
            } else {
                for (String line : snapshot.lines()) {
                    // Preserve stack trace indentation and blank lines when using the game's font.
                    String value = line.isEmpty() ? " " : line.replace("\t", "    ");
                    //? if >=26.1 {
                    /*wrap(Component.literal(value));
                    *///?} else if >=1.19 {
                    wrap(Text.literal(value));
                    //?} else {
                    /*wrap(new LiteralText(value));
                    *///?}
                }
            }
        }
        firstRow = following ? lastPage() : Math.min(firstRow, lastPage());
        older.active = firstRow > 0;
        newer.active = firstRow < lastPage();
        follow.setMessage(label(following ? "pause" : "resume"));
    }

    //? if >=26.1 {
    /*private void wrap(Component text) { rows.addAll(font.split(text, wrappedWidth)); }
    private static Component label(String key) { return Component.translatable("metrakron.log." + key); }
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xFF111315);
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.text(font, title, MARGIN, 8, 0xFFF1DEBB, false);
        for (int i = firstRow; i < Math.min(rows.size(), firstRow + pageSize()); i++)
            context.text(font, rows.get(i), MARGIN, FIRST_ROW_Y + (i - firstRow) * LINE_HEIGHT, 0xFFEEEEEE, false);
    }
    @Override public void onClose() { leave(); }
    *///?} else {
    private void wrap(Text text) { rows.addAll(textRenderer.wrapLines(text, wrappedWidth)); }
    private static Text label(String key) {
        //? if >=1.19 {
        return Text.translatable("metrakron.log." + key);
        //?} else {
        /*return new TranslatableText("metrakron.log." + key);
        *///?}
    }
    //? if >=1.20 {
    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xFF111315);
        super.render(context, mouseX, mouseY, delta);
        context.drawText(textRenderer, title, MARGIN, 8, 0xFFF1DEBB, false);
        for (int i = firstRow; i < Math.min(rows.size(), firstRow + pageSize()); i++)
            context.drawText(textRenderer, rows.get(i), MARGIN, FIRST_ROW_Y + (i - firstRow) * LINE_HEIGHT, 0xFFEEEEEE, false);
    }
    //?} else {
    /*@Override public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        fill(matrices, 0, 0, width, height, 0xFF111315);
        super.render(matrices, mouseX, mouseY, delta);
        textRenderer.draw(matrices, title, MARGIN, 8, 0xFFF1DEBB);
        for (int i = firstRow; i < Math.min(rows.size(), firstRow + pageSize()); i++)
            textRenderer.draw(matrices, rows.get(i), MARGIN, FIRST_ROW_Y + (i - firstRow) * LINE_HEIGHT, 0xFFEEEEEE);
    }
    *///?}
    @Override public void close() { leave(); }
    //?}

    private void leave() {
        //? if >=26.2 {
        /*minecraft.gui.setScreen(parent);
        *///?} else if >=26.1 {
        /*minecraft.setScreen(parent);
        *///?} else {
        client.setScreen(parent);
        //?}
    }

    @Override public void removed() {
        if (feed != null) feed.close();
        feed = null;
        super.removed();
    }
}
