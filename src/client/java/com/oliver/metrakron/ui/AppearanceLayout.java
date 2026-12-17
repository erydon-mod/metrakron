package com.oliver.metrakron.ui;

import com.oliver.metrakron.overlay.OverlayLayout;

/** Shared bounds for native menu hit targets and their custom artwork. */
record AppearanceLayout(int top, int header, int controlX, int controlWidth, boolean showPreview) {
    static final int CONTROL_HEIGHT = 20;
    static final int CONTROL_ROWS = 6;
    private static final int ROW_STRIDE = 22;
    private static final int TOP_INSET = 5;
    private static final int BOTTOM_INSET = 3;
    private static final int TITLE_HEIGHT = 18;
    private static final int PREVIEW_GAP = 3;
    private static final int LOGO_HEIGHT = 56;

    static AppearanceLayout fit(int width, int height) {
        boolean preview = height >= panelHeight(true);
        int header = height >= panelHeight(true) + LOGO_HEIGHT && width >= 248 ? LOGO_HEIGHT : 0;
        int controlWidth = Math.max(48, Math.min(216, width - 32));
        int top = TOP_INSET + Math.max(0, (height - panelHeight(preview) - header) / 2);
        return new AppearanceLayout(top, header, (width - controlWidth) / 2, controlWidth, preview);
    }

    private static int controlsOffset(boolean preview) {
        return TITLE_HEIGHT + (preview ? OverlayLayout.CONTENT_HEIGHT + PREVIEW_GAP : 0);
    }

    private static int panelHeight(boolean preview) {
        return TOP_INSET + controlsOffset(preview) + (CONTROL_ROWS - 1) * ROW_STRIDE
                + CONTROL_HEIGHT + BOTTOM_INSET;
    }

    int rowY(int row) { return top + header + controlsOffset(showPreview) + row * ROW_STRIDE; }
    int previewY() { return top + header + TITLE_HEIGHT; }
    int panelX() { return controlX - 8; }
    int panelY() { return top - TOP_INSET; }
    int panelWidth() { return controlWidth + 16; }
    int panelHeight() { return panelHeight(showPreview) + header; }
    int footerWidth() { return (controlWidth - 12) / 3; }
    int titleCenterX() { return controlX + controlWidth / 2; }
    int titleCenterY() { return top + header + 8; }
    int titleWidth() { return Math.max(1, controlWidth - (header == 0 ? 40 : 0)); }
    int finishSwatchX() { return controlX + controlWidth - 16; }
}
