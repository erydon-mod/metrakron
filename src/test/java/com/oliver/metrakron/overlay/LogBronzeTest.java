package com.oliver.metrakron.overlay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogBronzeTest {
    @Test void highlightsCollectionNamesInMessagesAndResourceIds() {
        var line = new LoadingLogLine("🪴 [WARN] ERYDON Daedalon.jar themelios:tile "
                + "Lithotheca/Lithotecha botanikos", LogSeverity.WARN);
        assertEquals(List.of("ERYDON", "Daedalon", "themelios", "Lithotheca", "Lithotecha", "botanikos"),
                line.bronzeSpans().stream().map(span -> line.text().substring(span.start(), span.end())).toList());
        assertEquals(LogSeverity.WARN, line.severity());
    }

    @Test void ignoresNamesEmbeddedInsideUnrelatedWords() {
        var line = new LoadingLogLine("preerydon botanikosaurus daedalonium themelios12", LogSeverity.NORMAL);
        assertTrue(line.bronzeSpans().isEmpty());
    }
}
