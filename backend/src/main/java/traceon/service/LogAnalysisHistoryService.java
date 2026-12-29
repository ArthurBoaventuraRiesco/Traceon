package traceon.service;

import org.springframework.stereotype.Service;
import traceon.model.AnalysisOperation;
import traceon.model.LogAnalysisHistoryEntry;
import traceon.model.LogStatistics;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LogAnalysisHistoryService {

    private static final int MAX_ENTRIES = 100;
    private final Deque<LogAnalysisHistoryEntry> history = new ArrayDeque<>();

    public synchronized LogAnalysisHistoryEntry record(AnalysisOperation operation, LogStatistics statistics) {
        var entry = new LogAnalysisHistoryEntry(UUID.randomUUID(), Instant.now(), operation, statistics);
        history.addFirst(entry);
        if (history.size() > MAX_ENTRIES) {
            history.removeLast();
        }
        return entry;
    }

    public synchronized List<LogAnalysisHistoryEntry> findAll() {
        return List.copyOf(history);
    }

    public synchronized Optional<LogAnalysisHistoryEntry> findById(UUID id) {
        return history.stream().filter(entry -> entry.id().equals(id)).findFirst();
    }
}
