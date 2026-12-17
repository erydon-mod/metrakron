package com.oliver.metrakron.overlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Breaks a snapshot into measured rows for both the Java2D and bitmap renderers. */
public final class LogLayout {
    private static final String WORD = "[\\p{L}\\p{M}\\p{N}]";
    private static final Pattern NAME = Pattern.compile("(?<!" + WORD + ")(?:"
            + Stream.of(LogLogo.values()).map(Enum::name).collect(Collectors.joining("|"))
            + "|lithotecha)(?!" + WORD + ")", Pattern.CASE_INSENSITIVE);
    private static final String ELLIPSIS = "...";

    public record Run(String text, LogLogo logo, double x, double width) {}
    public record Row(LogSeverity severity, List<Run> runs) {
        // Only rows with artwork need the extra height to keep the lettering legible.
        public int slots() {
            for (Run run : runs) if (run.logo() != null) return 2;
            return 1;
        }
    }

    public static int logoHeight(int rowHeight) { return 2 * rowHeight - 1; }

    private final int width;
    private final ToDoubleFunction<String> measure;
    private final ToDoubleFunction<LogLogo> logoWidth;
    private final List<Row> lines = new ArrayList<>();
    private final List<Run> runs = new ArrayList<>();
    private double x;

    private LogLayout(int width, ToDoubleFunction<String> measure, ToDoubleFunction<LogLogo> logoWidth) {
        this.width = width;
        this.measure = measure;
        this.logoWidth = logoWidth;
    }

    public static List<Row> rows(LatestLogFeed.Snapshot snapshot, int maxRows, int width, boolean wrap,
                                 ToDoubleFunction<String> measure, ToDoubleFunction<LogLogo> logoWidth) {
        if (snapshot == null || maxRows <= 0 || width <= 0) return List.of();
        var layout = new LogLayout(width, measure, logoWidth);
        var messages = snapshot.displayLines(maxRows);
        var pinned = new ArrayList<Row>();
        var live = new ArrayList<Row>();
        int errorsLeft = (int) messages.stream().filter(line -> line.severity() == LogSeverity.ERROR).count();
        int pinBudget = errorsLeft == messages.size() ? maxRows : Math.max(1, maxRows / 4);
        int remaining = maxRows;
        for (LoadingLogLine message : messages) {
            if (message.severity() == LogSeverity.ERROR) {
                // Reserve space for all pinned errors, including those with artwork.
                errorsLeft--;
                int available = pinBudget - pinned.size() - errorsLeft;
                int slots = remaining - 2 * errorsLeft;
                if (maxRows < 4 && !snapshot.recent().isEmpty()) slots = 1;
                remaining -= layout.addMessage(pinned, message, wrap ? available : 1, slots);
            } else {
                layout.addMessage(live, message, wrap ? remaining : 1, remaining);
            }
        }
        int liveStart = live.size();
        while (liveStart > 0 && remaining >= live.get(liveStart - 1).slots()) {
            remaining -= live.get(--liveStart).slots();
        }
        pinned.addAll(live.subList(liveStart, live.size()));
        return List.copyOf(pinned);
    }

    private int addMessage(List<Row> output, LoadingLogLine line, int limit, int slots) {
        lines.clear();
        String text = line.text().replace("\t", "    ");
        var match = NAME.matcher(text);
        int cursor = 0;
        while (slots >= 2 && lines.size() < limit && match.find()) {
            String token = match.group();
            LogLogo logo = token.equalsIgnoreCase("lithotecha")
                    ? LogLogo.LITHOTHECA : LogLogo.valueOf(token.toUpperCase(Locale.ROOT));
            double size = logoWidth.applyAsDouble(logo);
            if (size <= 0 || size + 2 > width) continue;
            addText(text.substring(cursor, match.start()), line.severity(), limit);
            if (x + size + 2 > width) endRow(line.severity());
            if (lines.size() >= limit) break;
            runs.add(new Run(token, logo, x + 1, size));
            x += size + 2;
            cursor = match.end();
        }
        if (lines.size() < limit) {
            addText(text.substring(cursor), line.severity(), limit);
        }
        boolean clipped = lines.size() >= limit;
        if (!clipped) endRow(line.severity());
        int used = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (used + lines.get(i).slots() > slots) {
                lines.subList(i, lines.size()).clear();
                clipped = true;
                break;
            }
            used += lines.get(i).slots();
        }
        if (clipped && !lines.isEmpty()) {
            int before = lines.get(lines.size() - 1).slots();
            markClipped();
            used += lines.get(lines.size() - 1).slots() - before;
        }
        output.addAll(lines);
        return used;
    }

    private void addText(String text, LogSeverity severity, int limit) {
        while (!text.isEmpty() && lines.size() < limit) {
            int end = fittingEnd(text, width - x);
            if (end < text.length() && limit > 1) {
                int space = text.lastIndexOf(' ', end);
                if (space > 0) end = space;
            }
            if (end > 0) {
                String visible = text.substring(0, end);
                double size = measure.applyAsDouble(visible);
                runs.add(new Run(visible, null, x, size));
                x += size;
            }
            if (end == text.length()) return;
            if (runs.isEmpty()) return; // The available space is narrower than one glyph.
            endRow(severity);
            text = text.substring(end).stripLeading();
        }
    }

    private void endRow(LogSeverity severity) {
        if (runs.isEmpty()) return;
        lines.add(new Row(severity, List.copyOf(runs)));
        runs.clear();
        x = 0;
    }

    private void markClipped() {
        double dots = measure.applyAsDouble(ELLIPSIS);
        if (dots > width) return;
        Row last = lines.get(lines.size() - 1);
        runs.addAll(last.runs());
        double right = width - dots;
        while (!runs.isEmpty()) {
            Run run = runs.get(runs.size() - 1);
            if (run.x() + run.width() <= right) break;
            runs.remove(runs.size() - 1);
            if (run.logo() == null && run.x() < right) {
                String visible = run.text().substring(0, fittingEnd(run.text(), right - run.x())).stripTrailing();
                if (!visible.isEmpty()) {
                    runs.add(new Run(visible, null, run.x(), measure.applyAsDouble(visible)));
                    break;
                }
            }
        }
        double left = 0;
        if (!runs.isEmpty()) {
            Run previous = runs.get(runs.size() - 1);
            left = previous.x() + previous.width();
        }
        runs.add(new Run(ELLIPSIS, null, left, dots));
        lines.set(lines.size() - 1, new Row(last.severity(), List.copyOf(runs)));
        runs.clear();
    }

    private int fittingEnd(String text, double available) {
        if (measure.applyAsDouble(text) <= available) return text.length();
        int low = 0;
        int high = text.codePointCount(0, text.length());
        while (low + 1 < high) {
            int middle = (low + high) >>> 1;
            int end = text.offsetByCodePoints(0, middle);
            if (measure.applyAsDouble(text.substring(0, end)) <= available) low = middle;
            else high = middle;
        }
        return text.offsetByCodePoints(0, low);
    }
}
