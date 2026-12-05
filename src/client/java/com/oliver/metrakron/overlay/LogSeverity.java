package com.oliver.metrakron.overlay;

import java.util.Optional;
import java.util.regex.Pattern;

public enum LogSeverity {
    NORMAL(0xFFFFFFFF),
    WARN(0xFFFFDF50),
    ERROR(0xFFFF6262);

    private static final Pattern HEADER = Pattern.compile(
            "^\\[(?:\\d{4}-\\d{2}-\\d{2}[ T])?\\d{2}:\\d{2}:\\d{2}(?:[.,]\\d+)?\\]\\s+"
                    + "\\[[^\\]\\r\\n]+/(TRACE|DEBUG|INFO|WARN(?:ING)?|ERROR|FATAL)\\](?=[:\\s]|$)");

    private final int argb;

    LogSeverity(int argb) {
        this.argb = argb;
    }

    public int argb() {
        return argb;
    }

    /** Identifies the level in a Minecraft log header. Continuation lines have no header. */
    public static Optional<LogSeverity> headerLevel(String line) {
        var match = HEADER.matcher(line);
        if (!match.find()) return Optional.empty();
        return Optional.of(switch (match.group(1)) {
            case "WARN", "WARNING" -> WARN;
            case "ERROR", "FATAL" -> ERROR;
            default -> NORMAL;
        });
    }
}
