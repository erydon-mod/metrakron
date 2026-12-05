package com.oliver.metrakron.overlay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogExportTest {
    @TempDir Path gameDir;

    @Test void exportsSelectedRecordsAndTheirCompleteContinuationsInOrder() throws IOException {
        List<String> warning = List.of(
                "[12:00:01] [Render thread/WARN]: Cannot read world data",
                "java.io.IOException: Missing level file",
                "\tat example.World.read(World.java:31)",
                "",
                "Caused by: java.io.FileNotFoundException",
                "\t... 2 more");
        List<String> error = List.of(
                "[12:00:03] [Worker-Main-2/ERROR]: Could not generate spawn",
                "java.lang.IllegalStateException: Unknown registry key",
                "\tat example.World.generate(World.java:41)",
                "");
        var latest = new ArrayList<String>();
        latest.add("Unattached log prelude");
        latest.add("[12:00:00] [Render thread/INFO]: This message contains WARN and ERROR");
        latest.addAll(warning);
        latest.add("[12:00:02] [Server thread/DEBUG]: Extra details");
        latest.add("Not a continuation of the warning");
        latest.addAll(error);
        latest.add("[12:00:04] [Render thread/INFO]: Finished");
        Files.write(latestLog(), latest, StandardCharsets.UTF_8);
        Files.writeString(gameDir.resolve("logs/older.log"), "[12:00:00] [main/ERROR]: Previous session");

        assertEquals(warning, Files.readAllLines(LogExport.write(gameDir, LogExport.Selection.WARNINGS)));
        assertEquals(error, Files.readAllLines(LogExport.write(gameDir, LogExport.Selection.ERRORS)));
        var combined = new ArrayList<>(warning);
        combined.addAll(error);
        assertEquals(combined, Files.readAllLines(LogExport.write(gameDir, LogExport.Selection.BOTH)));
    }

    @Test void producesUniqueCompletedTextFilesEvenWhenThereAreNoMatches() throws IOException {
        Files.writeString(latestLog(), "[12:00:00] [main/INFO]: Started");
        Path first = LogExport.write(gameDir, LogExport.Selection.WARNINGS);
        Path second = LogExport.write(gameDir, LogExport.Selection.WARNINGS);

        assertTrue(first.isAbsolute());
        assertEquals(gameDir.resolve("logs/metrakron"), first.getParent());
        assertTrue(first.getFileName().toString().endsWith(".txt"));
        assertTrue(second.getFileName().toString().endsWith(".txt"));
        assertNotEquals(first, second);
        assertEquals(0, Files.size(first));
        assertEquals(0, Files.size(second));
        try (var outputs = Files.list(first.getParent())) {
            assertEquals(Set.of(first, second), outputs.collect(Collectors.toSet()));
        }
    }

    @Test void replacesInvalidUtf8AndPreservesValidCharacters() throws IOException {
        String prefix = "[12:00:00] [main/WARN]: écrit ";
        byte[] original = prefix.getBytes(StandardCharsets.UTF_8);
        byte[] malformed = Arrays.copyOf(original, original.length + 3);
        malformed[original.length] = (byte) 0xC3;
        malformed[original.length + 1] = '(';
        malformed[original.length + 2] = '\n';
        Files.write(latestLog(), malformed);

        Path exported = LogExport.write(gameDir, LogExport.Selection.WARNINGS);
        assertEquals(List.of(prefix + "\uFFFD("), Files.readAllLines(exported));
    }

    @Test void missingCurrentLogDoesNotCreateAnExport() {
        assertThrows(NoSuchFileException.class, () -> LogExport.write(gameDir, LogExport.Selection.BOTH));
        assertFalse(Files.exists(gameDir.resolve("logs/metrakron")));
    }

    private Path latestLog() throws IOException {
        return Files.createDirectories(gameDir.resolve("logs")).resolve("latest.log");
    }
}
