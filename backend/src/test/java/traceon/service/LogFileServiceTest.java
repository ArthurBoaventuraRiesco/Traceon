package traceon.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import traceon.analyzer.LogAnalyzer;
import traceon.model.LogEntry;
import traceon.model.LogLevel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogFileServiceTest {

    @TempDir
    Path directory;

    private final LogFileService service = new LogFileService(new LogAnalyzer());

    @ParameterizedTest
    @ValueSource(strings = {"application.log", "application.txt", "application.TXT"})
    void readsValidEntriesFromUtf8File(String fileName) throws IOException {
        var file = directory.resolve(fileName);
        Files.writeString(file, """
                2026-12-01 08:00:00 INFO Aplicação iniciada
                registro fora do formato
                2026-12-01 08:01:00 ERROR Falha ao carregar o catálogo
                """, StandardCharsets.UTF_8);

        var expected = List.of(
                new LogEntry(LocalDateTime.of(2026, 12, 1, 8, 0),
                        LogLevel.INFO, "Aplicação iniciada"),
                new LogEntry(LocalDateTime.of(2026, 12, 1, 8, 1),
                        LogLevel.ERROR, "Falha ao carregar o catálogo")
        );

        assertEquals(expected, service.analyze(file));
    }

    @Test
    void returnsNoEntriesForAnEmptyFile() throws IOException {
        var file = Files.createFile(directory.resolve("empty.log"));

        assertTrue(service.analyze(file).isEmpty());
    }

    @Test
    void rejectsAnUnsupportedExtension() throws IOException {
        var file = Files.createFile(directory.resolve("application.csv"));

        assertThrows(IllegalArgumentException.class, () -> service.analyze(file));
    }

    @Test
    void reportsAnErrorWhenTheFileIsMissing() {
        var file = directory.resolve("missing.log");

        assertThrows(IOException.class, () -> service.analyze(file));
    }

    @Test
    void reportsAnErrorWhenTheFileIsNotValidUtf8() throws IOException {
        var file = Files.write(directory.resolve("invalid.log"), new byte[] {(byte) 0xFF});

        assertThrows(IOException.class, () -> service.analyze(file));
    }
}
