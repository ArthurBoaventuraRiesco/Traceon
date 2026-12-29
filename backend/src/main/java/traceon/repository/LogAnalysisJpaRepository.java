package traceon.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LogAnalysisJpaRepository extends JpaRepository<LogAnalysisHistoryEntity, UUID> {

    List<LogAnalysisHistoryEntity> findAllByOrderByAnalyzedAtDescIdDesc(Pageable pageable);
}
