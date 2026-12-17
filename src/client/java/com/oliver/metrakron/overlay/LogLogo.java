package com.oliver.metrakron.overlay;

import java.util.Locale;

/** Full-name plaques from the 128-pixel transparent marketing exports. */
public enum LogLogo {
    ERYDON(53), DAEDALON(46), THEMELIOS(44), LITHOTHECA(40), METRAKRON(38), BOTANIKOS(35);

    private final int imageHeight;
    private final String resource;

    LogLogo(int height) {
        imageHeight = height;
        resource = "/assets/metrakron/textures/gui/log_logo_" + name().toLowerCase(Locale.ROOT) + ".png";
    }

    public String resource() { return resource; }
    public int imageWidth() { return 128; }
    public int imageHeight() { return imageHeight; }
    public double widthForHeight(int height) { return height * (double) imageWidth() / imageHeight; }
}
