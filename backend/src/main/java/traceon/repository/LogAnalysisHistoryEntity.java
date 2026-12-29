package traceon.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import traceon.model.AnalysisOperation;
import traceon.model.LogAnalysisHistoryEntry;
import traceon.model.LogStatistics;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "log_analysis_history")
public class LogAnalysisHistoryEntity {

    @Id
    private UUID id;

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AnalysisOperation operation;

    @Column(name = "total_logs", nullable = false)
    private int totalLogs;

    @Column(name = "info_count", nullable = false)
    private int infoCount;

    @Column(name = "warn_count", nullable = false)
    private int warnCount;

    @Column(name = "error_count", nullable = false)
    private int errorCount;

    @Column(name = "debug_count", nullable = false)
    private int debugCount;

    @Column(name = "error_percentage", nullable = false)
    private double errorPercentage;

    protected LogAnalysisHistoryEntity() {
    }

    public LogAnalysisHistoryEntity(LogAnalysisHistoryEntry entry) {
        id = entry.id();
        analyzedAt = entry.analyzedAt();
        operation = entry.operation();
        var statistics = entry.statistics();
        totalLogs = statistics.totalLogs();
        infoCount = statistics.infoCount();
        warnCount = statistics.warnCount();
        errorCount = statistics.errorCount();
        debugCount = statistics.debugCount();
        errorPercentage = statistics.errorPercentage();
    }

    public LogAnalysisHistoryEntry toModel() {
        var statistics = new LogStatistics(totalLogs, infoCount, warnCount, errorCount, debugCount, errorPercentage);
        return new LogAnalysisHistoryEntry(id, analyzedAt, operation, statistics);
    }
}
