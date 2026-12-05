package com.oliver.metrakron.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BitmapCinzelFontFitTest {
    @Test void keepsAnExactlyFittingLineAndFitsTheOmissionMarkerWithinItsBudget() {
        assertEquals(new BitmapCinzelFont.FittedLine("log", 3),
                BitmapCinzelFont.fitLine("log", 6, ignored -> 2));
        assertEquals(new BitmapCinzelFont.FittedLine("lo...", 2),
                BitmapCinzelFont.fitLine("loading", 7, codePoint -> codePoint == '.' ? 1 : 2));
        assertEquals(new BitmapCinzelFont.FittedLine("lo", 2),
                BitmapCinzelFont.fitLine("loading", 2, ignored -> 1));
    }

    @Test void truncationNeverSplitsASupplementaryCharacter() {
        String codePoint = new String(Character.toChars(0x1F6E0));
        String line = "a" + codePoint + "bcdef";
        assertEquals(new BitmapCinzelFont.FittedLine("a" + codePoint + "...", 3),
                BitmapCinzelFont.fitLine(line, 5, ignored -> 1));
    }
}
