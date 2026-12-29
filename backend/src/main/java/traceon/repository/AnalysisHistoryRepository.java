package traceon.repository;

import traceon.model.LogAnalysisHistoryEntry;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnalysisHistoryRepository {

    int MAX_RECENT_ENTRIES = 100;

    LogAnalysisHistoryEntry save(LogAnalysisHistoryEntry entry);

    List<LogAnalysisHistoryEntry> findRecent();

    Optional<LogAnalysisHistoryEntry> findById(UUID id);
}
