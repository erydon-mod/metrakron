package com.oliver.metrakron.overlay;

import java.util.Locale;

/** Local full-name animation sheets. Only the displayed frame is scaled into a log row. */
public enum LogLogo {
    ERYDON(40, 120), DAEDALON(34, 156), THEMELIOS(33, 142),
    LITHOTHECA(30, 163), METRAKRON(29, 174), BOTANIKOS(26, 152);

    public static final int FRAME_WIDTH = 96;

    private final int frameHeight;
    private final int frames;
    private final String resource;

    LogLogo(int frameHeight, int frames) {
        this.frameHeight = frameHeight;
        this.frames = frames;
        resource = "/assets/metrakron/textures/gui/log_logo_" + name().toLowerCase(Locale.ROOT) + ".png";
    }

    public String resource() { return resource; }
    public int frameHeight() { return frameHeight; }
    public int frames() { return frames; }
    public int atlasWidth() { return FRAME_WIDTH * LogoAnimation.COLUMNS; }
    public int atlasHeight() { return frameHeight * ((frames + LogoAnimation.COLUMNS - 1) / LogoAnimation.COLUMNS); }
    public int frame(long nowNanos) { return LogoAnimation.frame(nowNanos, frames); }
    public int frameX(int frame) { return frame % LogoAnimation.COLUMNS * FRAME_WIDTH; }
    public int frameY(int frame) { return frame / LogoAnimation.COLUMNS * frameHeight; }

    public double widthForHeight(int height) {
        // Use the original 128 px proportions so rounding the smaller tiles never changes line wrapping.
        int originalHeight = switch (this) {
            case ERYDON -> 53;
            case DAEDALON -> 46;
            case THEMELIOS -> 44;
            case LITHOTHECA -> 40;
            case METRAKRON -> 38;
            case BOTANIKOS -> 35;
        };
        return height * 128.0 / originalHeight;
    }
}
