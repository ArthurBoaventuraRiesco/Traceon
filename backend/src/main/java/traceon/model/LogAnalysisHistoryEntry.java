package traceon.model;

import java.time.Instant;
import java.util.UUID;

public record LogAnalysisHistoryEntry(
        UUID id,
        Instant analyzedAt,
        AnalysisOperation operation,
        LogStatistics statistics
) {
}
