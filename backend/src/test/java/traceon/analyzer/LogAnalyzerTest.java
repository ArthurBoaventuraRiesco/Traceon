package traceon.analyzer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import traceon.model.LogEntry;
import traceon.model.LogLevel;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogAnalyzerTest {

    private final LogAnalyzer analyzer = new LogAnalyzer();

    @Test
    void parsesTimestampLevelAndFullMessage() {
        var expected = new LogEntry(
                LocalDateTime.of(2026, 11, 27, 10, 15, 42),
                LogLevel.ERROR,
                "Falha ao carregar o catálogo"
        );

        var result = analyzer.parseLine(
                "2026-11-27 10:15:42 ERROR Falha ao carregar o catálogo");

        assertEquals(Optional.of(expected), result);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "2026-02-30 10:15:42 ERROR Data inválida",
            "2026-11-27 10:15:42 FATAL Nível desconhecido",
            "2026-11-27 10:15:42 WARN"
    })
    void rejectsInvalidLines(String line) {
        assertTrue(analyzer.parseLine(line).isEmpty());
    }
}