package traceon.service;

import org.junit.jupiter.api.Test;
import traceon.model.AnalysisOperation;
import traceon.model.LogStatistics;
import traceon.repository.InMemoryAnalysisHistoryRepository;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LogAnalysisHistoryServiceTest {

    private static final LogStatistics STATISTICS = new LogStatistics(3, 1, 1, 1, 0, 33.33);
    private final LogAnalysisHistoryService history = new LogAnalysisHistoryService(new InMemoryAnalysisHistoryRepository());

    @Test
    void startsEmpty() {
        assertTrue(history.findAll().isEmpty());
        assertTrue(history.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void recordsUniqueIdsAndReturnsNewestFirst() {
        var first = history.record(AnalysisOperation.RECORDS, STATISTICS);
        var second = history.record(AnalysisOperation.STATISTICS, STATISTICS);
        assertNotEquals(first.id(), second.id());
        assertNotNull(second.analyzedAt());
        assertEquals(AnalysisOperation.STATISTICS, second.operation());
        assertEquals(STATISTICS, second.statistics());
        assertEquals(List.of(second, first), history.findAll());
        assertEquals(first, history.findById(first.id()).orElseThrow());
    }

    @Test
    void retainsOnlyLatestHundredEntries() {
        var oldest = history.record(AnalysisOperation.RECORDS, STATISTICS);
        for (int i = 0; i < 99; i++) {
            history.record(AnalysisOperation.RECORDS, STATISTICS);
        }
        var newest = history.record(AnalysisOperation.CSV_EXPORT, STATISTICS);
        assertEquals(100, history.findAll().size());
        assertEquals(newest, history.findAll().getFirst());
        assertTrue(history.findById(oldest.id()).isEmpty());
    }

    @Test
    void returnsAnImmutableSnapshot() {
        var entry = history.record(AnalysisOperation.RECORDS, STATISTICS);
        var snapshot = history.findAll();
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        history.record(AnalysisOperation.ERROR_GROUPS, STATISTICS);
        assertEquals(List.of(entry), snapshot);
        assertEquals(2, history.findAll().size());
    }
}
