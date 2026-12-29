package traceon.repository;

import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import traceon.model.LogAnalysisHistoryEntry;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Profile("postgres")
public class PostgresAnalysisHistoryRepository implements AnalysisHistoryRepository {

    private final LogAnalysisJpaRepository repository;

    public PostgresAnalysisHistoryRepository(LogAnalysisJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public LogAnalysisHistoryEntry save(LogAnalysisHistoryEntry entry) {
        return repository.save(new LogAnalysisHistoryEntity(entry)).toModel();
    }

    @Override
    public List<LogAnalysisHistoryEntry> findRecent() {
        return repository.findAllByOrderByAnalyzedAtDescIdDesc(PageRequest.of(0, MAX_RECENT_ENTRIES))
                .stream().map(LogAnalysisHistoryEntity::toModel).toList();
    }

    @Override
    public Optional<LogAnalysisHistoryEntry> findById(UUID id) {
        return repository.findById(id).map(LogAnalysisHistoryEntity::toModel);
    }
}
