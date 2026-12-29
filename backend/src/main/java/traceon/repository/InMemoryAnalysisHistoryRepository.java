package traceon.repository;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import traceon.model.LogAnalysisHistoryEntry;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Profile("!postgres")
public class InMemoryAnalysisHistoryRepository implements AnalysisHistoryRepository {

    private final Deque<LogAnalysisHistoryEntry> history = new ArrayDeque<>();

    @Override
    public synchronized LogAnalysisHistoryEntry save(LogAnalysisHistoryEntry entry) {
        history.addFirst(entry);
        if (history.size() > MAX_RECENT_ENTRIES) {
            history.removeLast();
        }
        return entry;
    }

    @Override
    public synchronized List<LogAnalysisHistoryEntry> findRecent() {
        return List.copyOf(history);
    }

    @Override
    public synchronized Optional<LogAnalysisHistoryEntry> findById(UUID id) {
        return history.stream().filter(entry -> entry.id().equals(id)).findFirst();
    }
}
