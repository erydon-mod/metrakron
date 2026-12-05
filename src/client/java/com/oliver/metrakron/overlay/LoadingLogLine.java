package com.oliver.metrakron.overlay;

import java.util.List;

public record LoadingLogLine(String text, LogSeverity severity, List<LogBronze.Span> bronzeSpans) {
    public LoadingLogLine {
        bronzeSpans = List.copyOf(bronzeSpans);
    }

    public LoadingLogLine(String text, LogSeverity severity) {
        this(text, severity, LogBronze.spans(text));
    }
}
