package traceon.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import traceon.TraceonApplication;
import traceon.model.AnalysisOperation;
import traceon.model.LogAnalysisHistoryEntry;
import traceon.model.LogStatistics;
import traceon.service.LogAnalysisHistoryService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "TRACEON_POSTGRES_IT", matches = "true")
class PostgresAnalysisHistoryIntegrationTest {

    @Test
    void persistsAcrossApplicationRestartsAndLimitsRecentListing() {
        var statistics = new LogStatistics(3, 1, 1, 1, 0, 33.33);
        LogAnalysisHistoryEntry oldest;
        LogAnalysisHistoryEntry latest;
        try (var context = startApplication()) {
            var history = context.getBean(LogAnalysisHistoryService.class);
            var repository = context.getBean(AnalysisHistoryRepository.class);
            assertInstanceOf(PostgresAnalysisHistoryRepository.class, repository);
            assertTrue(history.findAll().isEmpty(), "Use a new, dedicated empty PostgreSQL test database");
            oldest = repository.save(new LogAnalysisHistoryEntry(UUID.randomUUID(),
                    Instant.parse("2026-12-01T00:00:00Z"), AnalysisOperation.RECORDS, statistics));
            for (int i = 1; i <= 99; i++) {
                repository.save(new LogAnalysisHistoryEntry(UUID.randomUUID(), oldest.analyzedAt().plusSeconds(i),
                        AnalysisOperation.ERROR_GROUPS, statistics));
            }
            latest = history.record(AnalysisOperation.STATISTICS, statistics);
        }
        try (var context = startApplication()) {
            var history = context.getBean(LogAnalysisHistoryService.class);
            List<LogAnalysisHistoryEntry> recent = history.findAll();
            assertEquals(100, recent.size());
            assertEquals(latest, recent.getFirst());
            assertEquals(oldest, history.findById(oldest.id()).orElseThrow());
            assertEquals(latest, history.findById(latest.id()).orElseThrow());
            assertTrue(recent.stream().noneMatch(entry -> entry.id().equals(oldest.id())));
            assertTrue(history.findById(UUID.randomUUID()).isEmpty());
        }
    }

    private ConfigurableApplicationContext startApplication() {
        return new SpringApplicationBuilder(TraceonApplication.class)
                .profiles("postgres")
                .web(WebApplicationType.NONE)
                .run();
    }
}
