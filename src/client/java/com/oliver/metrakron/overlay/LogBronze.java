package com.oliver.metrakron.overlay;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Raised bronze lettering for Collection names in the loading log. */
public final class LogBronze {
    public static final int FACE = 0xFFD09253;
    public static final int HIGHLIGHT = 0xFFFFD39B;
    public static final int SHADOW = 0xFF733B1E;

    private static final Pattern MOD_NAME = Pattern.compile(
            "(?<![\\p{L}\\p{M}\\p{N}])(?:erydon|daedalon|themelios|lithotheca|lithotecha|botanikos)(?![\\p{L}\\p{M}\\p{N}])",
            Pattern.CASE_INSENSITIVE);

    private LogBronze() {}

    public record Span(int start, int end) {}

    static List<Span> spans(String text) {
        var matcher = MOD_NAME.matcher(text);
        if (!matcher.find()) return List.of();
        var spans = new ArrayList<Span>();
        do {
            spans.add(new Span(matcher.start(), matcher.end()));
        } while (matcher.find());
        return List.copyOf(spans);
    }
}
