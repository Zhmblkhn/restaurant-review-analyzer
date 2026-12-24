package kz.reviewlens.repository;

import kz.reviewlens.model.Analysis;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisRepository extends JpaRepository<Analysis, Long> {

    boolean existsByReviewIdAndModelVersion(Long reviewId, String modelVersion);
}
