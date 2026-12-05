package com.oliver.metrakron.overlay;

public final class OverlayLayout {
    public static final int PANEL_WIDTH = 216;
    public static final int LOGO_HEADER_HEIGHT = 48;
    public static final int CONTENT_HEIGHT = 80;
    public static final int PANEL_HEIGHT = CONTENT_HEIGHT + LOGO_HEADER_HEIGHT;
    public static final int MARGIN = 6;
    public static final int LOG_PANEL_WIDTH = 420;
    public static final int LOG_INSET = 12;
    public static final int LOG_BOX_PADDING = 4;
    public static final int LOG_BACKGROUND = 0xFF000000;
    public static final int LOG_TOP_PADDING = 8;
    public static final int LOG_LINE_HEIGHT = 10;
    public static final int LOG_BOTTOM_PADDING = 8;
    public static final int LOG_MAX_LINES = LatestLogFeed.MAX_LINES;
    public static final int LOG_SECTION_HEIGHT = LOG_TOP_PADDING
            + LOG_MAX_LINES * LOG_LINE_HEIGHT + LOG_BOTTOM_PADDING;

    static int panelWidth(boolean showLoadingLog) {
        return showLoadingLog ? LOG_PANEL_WIDTH : PANEL_WIDTH;
    }

    private OverlayLayout() {
    }
}
