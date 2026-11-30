package com.oliver.metrakron.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BitmapCinzelFontFitTest {
    @Test void keepsAnExactlyFittingLineAndFitsTheOmissionMarkerWithinItsBudget() {
        assertEquals("log", BitmapCinzelFont.fitLine("log", 6, ignored -> 2));
        assertEquals("lo...", BitmapCinzelFont.fitLine("loading", 7, codePoint -> codePoint == '.' ? 1 : 2));
        assertEquals("lo", BitmapCinzelFont.fitLine("loading", 2, ignored -> 1));
    }

    @Test void truncationNeverSplitsASupplementaryCharacter() {
        String codePoint = new String(Character.toChars(0x1F6E0));
        String line = "a" + codePoint + "bcdef";
        assertEquals("a" + codePoint + "...", BitmapCinzelFont.fitLine(line, 5, ignored -> 1));
    }
}
