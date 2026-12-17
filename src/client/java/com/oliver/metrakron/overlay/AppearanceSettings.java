package com.oliver.metrakron.overlay;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.random.RandomGenerator;

/** Presentation only: never included in timing histories or profile fingerprints. */
public record AppearanceSettings(Stone stone, Typeface font, Metal metal, OverlayPosition position,
                                 boolean showLoadingLog, LogTextSize logTextSize, boolean wrapLogLines) {
    public AppearanceSettings(Stone stone, Typeface font, Metal metal, OverlayPosition position,
                              boolean showLoadingLog) {
        this(stone, font, metal, position, showLoadingLog, LogTextSize.NORMAL, true);
    }
    public AppearanceSettings(Stone stone, Typeface font, Metal metal, OverlayPosition position) {
        this(stone, font, metal, position, false);
    }
    public AppearanceSettings(Stone stone, Typeface font, Metal metal) {
        this(stone, font, metal, OverlayPosition.TOP_LEFT);
    }
    public enum Stone { NERIUM, AGANITE, ATERZON, BOREALIS, BRECTITE, CALACATTUM, CHALSTROM, CHRYSONYX, ETRUSCUS, GELASTRUM, GLACIUM, HESPERION, IMPERIUM, KELASTRION, KYLORION, LATMION, LAURENTIUM, MIELONYX, NOXOPLIS, PORPHYROS, PORTORIUM, PSAMATHEON, ROSINIUM, SANGUENITE, SELENEPHOS, SOLISTRA, STRIATUS }
    public enum Typeface { CINZEL, LATO, SPACEMONO }
    public enum Metal { BRONZE, SILVER }
    public enum LogTextSize {
        SMALL(7), NORMAL(8), LARGE(10);

        private final int pixels;

        LogTextSize(int pixels) { this.pixels = pixels; }

        public int pixels() { return pixels; }
    }
    public static final AppearanceSettings DEFAULT = new AppearanceSettings(Stone.GLACIUM, Typeface.CINZEL, Metal.BRONZE);
    private static volatile AppearanceSettings current = DEFAULT;
    public static AppearanceSettings current() { return current; }
    public static void preview(AppearanceSettings settings) { current = settings; }
    public AppearanceSettings withFinish(Stone nextStone, Metal nextMetal) {
        return new AppearanceSettings(nextStone, font, nextMetal, position, showLoadingLog, logTextSize, wrapLogLines);
    }

    public AppearanceSettings randomiseAppearance(RandomGenerator random) {
        var stones = Stone.values();
        var metals = Metal.values();
        var fonts = Typeface.values();
        int count = stones.length * metals.length;
        int current = stone.ordinal() * metals.length + metal.ordinal();
        int next = (current + random.nextInt(1, count)) % count;
        var nextFont = fonts[(font.ordinal() + random.nextInt(1, fonts.length)) % fonts.length];
        return new AppearanceSettings(stones[next / metals.length], nextFont, metals[next % metals.length],
                position, showLoadingLog, logTextSize, wrapLogLines);
    }

    public String fontId() { return font.name().toLowerCase(java.util.Locale.ROOT); }
    public String stoneResource() {
        String suffix = stone == Stone.KELASTRION || stone == Stone.SELENEPHOS ? "_quiet_panel.png" : "_panel.png";
        return "/assets/metrakron/textures/gui/" + stone.name().toLowerCase(java.util.Locale.ROOT) + suffix;
    }
    // Original stone colours remain untouched. Opposing shadows protect text over veins.
    public boolean darkText() {
        return switch (stone) {
            case BRECTITE, CALACATTUM, GELASTRUM, GLACIUM, KYLORION, LATMION,
                    MIELONYX, PSAMATHEON, ROSINIUM, SELENEPHOS, SOLISTRA, STRIATUS -> true;
            default -> false;
        };
    }
    public int shadowColor() { return darkText() ? 0xEEFFFFFF : 0xEE000000; }
    public int textColor() { return darkText() ? 0xFF111111 : 0xFFFFFFFF; }
    public int accentColor() {
        if (darkText()) return 0xFF302618;
        return metal == Metal.SILVER ? 0xFFE2E8ED : 0xFFE6CCA0;
    }
    public int metalColor(int bronze) {
        if (metal == Metal.BRONZE) return bronze;
        int level = Math.min(255, (int) (((bronze >> 16 & 255) * .299 + (bronze >> 8 & 255) * .587 + (bronze & 255) * .114) * 1.18));
        return (bronze & 0xFF000000) | level << 16 | level << 8 | Math.min(255, level + 6);
    }
    public static AppearanceSettings read(Path file) throws IOException {
        if (!Files.exists(file)) return DEFAULT;
        Properties p = new Properties();
        try (var input = Files.newInputStream(file)) { p.load(input); }
        return new AppearanceSettings(value(Stone.class, p.getProperty("stone"), DEFAULT.stone),
                value(Typeface.class, p.getProperty("font"), DEFAULT.font),
                value(Metal.class, p.getProperty("metal"), DEFAULT.metal),
                value(OverlayPosition.class, p.getProperty("position"), DEFAULT.position),
                Boolean.parseBoolean(p.getProperty("showLoadingLog")),
                value(LogTextSize.class, p.getProperty("logTextSize"), DEFAULT.logTextSize),
                !"false".equalsIgnoreCase(p.getProperty("wrapLogLines")));
    }
    private static <E extends Enum<E>> E value(Class<E> type, String name, E fallback) {
        try { return Enum.valueOf(type, name); } catch (IllegalArgumentException | NullPointerException ignored) { return fallback; }
    }
    public void save(Path file) throws IOException {
        Properties p = new Properties();
        p.setProperty("stone", stone.name()); p.setProperty("font", font.name()); p.setProperty("metal", metal.name());
        p.setProperty("position", position.name());
        p.setProperty("showLoadingLog", Boolean.toString(showLoadingLog));
        p.setProperty("logTextSize", logTextSize.name());
        p.setProperty("wrapLogLines", Boolean.toString(wrapLogLines));
        OverlayStateFile.writeProperties(file, p, "ERYDON Metrakron appearance");
    }
}
