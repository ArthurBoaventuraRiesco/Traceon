package traceon.analyzer;

import org.junit.jupiter.api.Test;
import traceon.model.LogEntry;
import traceon.model.LogLevel;
import traceon.model.LogStatistics;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogStatisticsTest {

    private final LogAnalyzer analyzer = new LogAnalyzer();

    @Test
    void countsAllLevelsAndCalculatesErrorPercentage() {
        var entries = List.of(entry(LogLevel.INFO), entry(LogLevel.WARN),
                entry(LogLevel.ERROR), entry(LogLevel.ERROR), entry(LogLevel.DEBUG));
        assertEquals(new LogStatistics(5, 1, 1, 2, 1, 40.0), analyzer.calculateStatistics(entries));
    }

    @Test
    void returnsZeroStatisticsForEmptyEntries() {
        assertEquals(new LogStatistics(0, 0, 0, 0, 0, 0.0), analyzer.calculateStatistics(List.of()));
    }

    @Test
    void roundsErrorPercentageToTwoDecimalPlaces() {
        var entries = List.of(entry(LogLevel.INFO), entry(LogLevel.WARN), entry(LogLevel.ERROR));
        assertEquals(new LogStatistics(3, 1, 1, 1, 0, 33.33), analyzer.calculateStatistics(entries));
    }

    @Test
    void returnsZeroPercentageWhenThereAreNoErrors() {
        assertEquals(new LogStatistics(1, 1, 0, 0, 0, 0.0),
                analyzer.calculateStatistics(List.of(entry(LogLevel.INFO))));
    }

    @Test
    void returnsOneHundredPercentWhenAllEntriesAreErrors() {
        assertEquals(new LogStatistics(2, 0, 0, 2, 0, 100.0),
                analyzer.calculateStatistics(List.of(entry(LogLevel.ERROR), entry(LogLevel.ERROR))));
    }

    private LogEntry entry(LogLevel level) {
        return new LogEntry(LocalDateTime.of(2026, 12, 1, 8, 0), level, "Synthetic log message");
    }
}
