package kz.reviewlens.repository;

import java.util.List;
import kz.reviewlens.model.ProcessingStatus;
import kz.reviewlens.model.Review;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByProcessingStatusOrderByAnalysisAttemptsAscIdAsc(ProcessingStatus status, Limit limit);
}
