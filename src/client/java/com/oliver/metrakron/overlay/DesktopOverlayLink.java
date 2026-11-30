package com.oliver.metrakron.overlay;

import java.awt.Desktop;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.URI;

final class DesktopOverlayLink {
    static final String LABEL = "erydon.co.uk";
    static final URI TARGET = URI.create("https://erydon.co.uk");

    static final int PANEL_HEIGHT = 96 + OverlayLayout.LOGO_HEADER_HEIGHT;
    static final int DETAIL_BASELINE = 70 + OverlayLayout.LOGO_HEADER_HEIGHT;
    static final int LINK_BASELINE = 84 + OverlayLayout.LOGO_HEADER_HEIGHT;
    static final int LINK_HIT_TOP = 76 + OverlayLayout.LOGO_HEADER_HEIGHT;
    static final int LINK_HIT_BOTTOM = 90 + OverlayLayout.LOGO_HEADER_HEIGHT;
    static final int LINK_HORIZONTAL_PADDING = 4;

    private DesktopOverlayLink() {
    }

    static int panelHeight(boolean showLoadingLog) {
        return showLoadingLog ? PANEL_HEIGHT + OverlayLayout.LOG_SECTION_HEIGHT : PANEL_HEIGHT;
    }

    static int timerOffset(boolean showLoadingLog) {
        return (OverlayLayout.panelWidth(showLoadingLog) - OverlayLayout.PANEL_WIDTH) / 2;
    }

    static boolean isPointerOver(
            int componentX,
            int componentY,
            int componentWidth,
            int componentHeight,
            int logicalLinkLeft,
            int logicalLinkRight,
            boolean showLoadingLog
    ) {
        if (componentWidth <= 0
                || componentHeight <= 0
                || logicalLinkLeft >= logicalLinkRight) {
            return false;
        }

        double logicalX = componentX * OverlayLayout.panelWidth(showLoadingLog) / (double) componentWidth
                - timerOffset(showLoadingLog);
        double logicalY = componentY * panelHeight(showLoadingLog) / (double) componentHeight;
        return logicalX >= logicalLinkLeft - LINK_HORIZONTAL_PADDING
                && logicalX <= logicalLinkRight + LINK_HORIZONTAL_PADDING
                && logicalY >= LINK_HIT_TOP
                && logicalY <= LINK_HIT_BOTTOM;
    }

    static boolean isActivation(
            int mouseButton,
            int componentX,
            int componentY,
            int componentWidth,
            int componentHeight,
            int logicalLinkLeft,
            int logicalLinkRight,
            boolean showLoadingLog
    ) {
        return mouseButton == MouseEvent.BUTTON1
                && isPointerOver(
                        componentX,
                        componentY,
                        componentWidth,
                        componentHeight,
                        logicalLinkLeft,
                        logicalLinkRight,
                        showLoadingLog
                );
    }

    static void openInBrowser() {
        Thread browserThread = new Thread(() -> {
            try {
                if (!Desktop.isDesktopSupported()) {
                    return;
                }
                Desktop desktop = Desktop.getDesktop();
                if (desktop.isSupported(Desktop.Action.BROWSE)) {
                    desktop.browse(TARGET);
                }
            } catch (IOException | RuntimeException ignored) {
                // A missing browser must never interrupt the independent loading clock.
            }
        }, "Metrakron ERYDON website");
        browserThread.setDaemon(true);
        browserThread.start();
    }
}
