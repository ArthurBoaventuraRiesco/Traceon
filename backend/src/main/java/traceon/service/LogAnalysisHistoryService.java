package traceon.service;

import org.springframework.stereotype.Service;
import traceon.model.AnalysisOperation;
import traceon.model.LogAnalysisHistoryEntry;
import traceon.model.LogStatistics;
import traceon.repository.AnalysisHistoryRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LogAnalysisHistoryService {

    private final AnalysisHistoryRepository repository;

    public LogAnalysisHistoryService(AnalysisHistoryRepository repository) {
        this.repository = repository;
    }

    public LogAnalysisHistoryEntry record(AnalysisOperation operation, LogStatistics statistics) {
        var entry = new LogAnalysisHistoryEntry(UUID.randomUUID(), Instant.now().truncatedTo(ChronoUnit.MICROS),
                operation, statistics);
        return repository.save(entry);
    }

    public List<LogAnalysisHistoryEntry> findAll() {
        return repository.findRecent();
    }

    public Optional<LogAnalysisHistoryEntry> findById(UUID id) {
        return repository.findById(id);
    }
}
