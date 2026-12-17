package com.oliver.metrakron.ui;

import java.util.ArrayList;
import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
*///?} else {
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
//? if >=1.20
import net.minecraft.client.gui.DrawContext;
//? if <1.19
/*import net.minecraft.text.TranslatableText;*/
//?}

/** Native widgets handle input, but their usual tooltip pass is skipped by the custom artwork. */
abstract class PortoriumScreen extends Screen {
    private final List<Control> controls = new ArrayList<>();

    //? if >=26.1 {
    /*private record Control(int x, int y, int width, Button button, List<FormattedCharSequence> tooltip) {}

    PortoriumScreen(Component title) { super(title); }
    *///?} else {
    private record Control(int x, int y, int width, ButtonWidget button, List<OrderedText> tooltip) {}

    PortoriumScreen(Text title) { super(title); }
    //?}

    @Override protected void init() {
        super.init();
        controls.clear();
    }

    //? if >=26.1 {
    /*final void registerControl(int x, int y, int w, Button widget, String key) {
    *///?} else {
    final void registerControl(int x, int y, int w, ButtonWidget widget, String key) {
    //?}
        // Leave room on either side of a centred pointer, including legacy tooltip margins.
        int wrapWidth = Math.max(48, Math.min(200, width / 2 - 20));
        String path = "tooltip.metrakron." + key;
        //? if >=26.1 {
        /*var lines = font.split(Component.translatable(path), wrapWidth);
        *///?} else if >=1.19 {
        var lines = textRenderer.wrapLines(Text.translatable(path), wrapWidth);
        //?} else {
        /*var lines = textRenderer.wrapLines(new TranslatableText(path), wrapWidth);
        *///?}
        controls.add(new Control(x, y, w, widget, lines));
    }

    final void drawControls(
            //? if >=26.1 {
            /*GuiGraphicsExtractor context,
            *///?} else if >=1.20 {
            DrawContext context,
            //?} else {
            /*LegacyDrawContext context,
            *///?}
            int mouseX, int mouseY, boolean silver) {
        Control hover = null, focus = null;
        for (Control control : controls) {
            boolean hovered = mouseX >= control.x && mouseX < control.x + control.width
                    && mouseY >= control.y && mouseY < control.y + AppearanceLayout.CONTROL_HEIGHT;
            var button = control.button;
            PortoriumSurfaces.menuButton(context, control.x, control.y, control.width,
                    button.getMessage().getString(), hovered || button.isFocused(), button.active, silver);
            if (button.active && hovered) hover = control;
            if (button.active && button.isFocused()) focus = control;
        }
        //? if >=26.1 {
        /*boolean keyboard = minecraft.getLastInputType().isKeyboard();
        *///?} else if >=1.19.4 {
        boolean keyboard = client.getNavigationType().isKeyboard();
        //?} else {
        /*boolean keyboard = false;
        *///?}
        if (hover == null && keyboard && focus != null) {
            hover = focus;
            mouseX = focus.x + focus.width / 2;
            mouseY = focus.y;
        }
        if (hover == null) return;
        //? if >=26.1 {
        /*context.setTooltipForNextFrame(font, hover.tooltip, mouseX, mouseY);
        *///?} else if >=1.20 {
        context.drawOrderedTooltip(textRenderer, hover.tooltip, mouseX, mouseY);
        //?} else {
        /*renderOrderedTooltip(context.getMatrices(), hover.tooltip, mouseX, mouseY);
        *///?}
    }
}
