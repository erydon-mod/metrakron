package com.oliver.metrakron.ui;

import com.oliver.metrakron.overlay.OverlayLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppearanceLayoutTest {
    @Test void artworkAndAllNativeControlRowsStayOnScreenAtSmallAndLargeSizes() {
        for (int width : new int[]{180, 240, 258, 320, 854}) for (int height : new int[]{160, 200, 240, 296, 360, 480}) {
            var layout = AppearanceLayout.fit(width, height);
            assertTrue(layout.panelX() >= 0 && layout.panelX() + layout.panelWidth() <= width);
            assertTrue(layout.panelY() >= 0 && layout.panelY() + layout.panelHeight() <= height);
            for (int row = 0; row < AppearanceLayout.CONTROL_ROWS; row++) {
                int y = layout.rowY(row);
                assertTrue(y >= layout.panelY());
                assertTrue(y + AppearanceLayout.CONTROL_HEIGHT <= layout.panelY() + layout.panelHeight());
                if (row > 0) {
                    assertTrue(y >= layout.rowY(row - 1) + AppearanceLayout.CONTROL_HEIGHT);
                }
            }
            if (layout.showPreview()) {
                assertTrue(layout.previewY() + OverlayLayout.CONTENT_HEIGHT <= layout.rowY(0));
            }
            assertTrue(layout.footerWidth() >= 1);
            assertTrue(layout.footerWidth() * 3 + 12 <= layout.controlWidth());
        }
    }

    @Test void normalSizeRetainsFullPreviewAndThreeFooterPositions() {
        var layout = AppearanceLayout.fit(320, 240);
        assertEquals(216, layout.controlWidth());
        assertEquals(52, layout.controlX());
        assertEquals(106, layout.rowY(0));
        assertEquals(68, layout.footerWidth());
        assertTrue(layout.showPreview());
        assertFalse(AppearanceLayout.fit(240, 200).showPreview());
    }

    @Test void titleSharesThePreviewCentreAndClearsTheCompactEmblemAndSwatch() {
        for (int width : new int[]{180, 181, 240, 258, 320, 854}) {
            for (int height : new int[]{160, 240, 296, 480}) {
                var layout = AppearanceLayout.fit(width, height);
                assertEquals(layout.controlX() + layout.controlWidth() / 2, layout.titleCenterX());
                assertEquals(layout.top() + layout.header() + 8, layout.titleCenterY());
                if (layout.header() == 0) {
                    int emblemRight = layout.controlX() + 16;
                    assertTrue(layout.titleCenterX() - layout.titleWidth() / 2 >= emblemRight + 4);
                    assertTrue(layout.titleCenterX() + layout.titleWidth() / 2 <= layout.finishSwatchX() - 4);
                }
            }
        }
    }
}
