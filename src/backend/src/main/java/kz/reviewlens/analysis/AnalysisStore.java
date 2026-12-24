package kz.reviewlens.analysis;

import java.util.List;
import kz.reviewlens.model.Analysis;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.ProcessingStatus;
import kz.reviewlens.model.Review;
import kz.reviewlens.repository.AnalysisRepository;
import kz.reviewlens.repository.ReviewRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads reviews that wait for analysis and saves the results. */
@Service
public class AnalysisStore {

    static final int MAX_ATTEMPTS = 3;

    private final ReviewRepository reviews;
    private final AnalysisRepository analyses;

    public AnalysisStore(ReviewRepository reviews, AnalysisRepository analyses) {
        this.reviews = reviews;
        this.analyses = analyses;
    }

    @Transactional(readOnly = true)
    public List<PendingReview> getPending(int limit) {
        return reviews.findByProcessingStatusOrderByAnalysisAttemptsAscIdAsc(
                        ProcessingStatus.PENDING, Limit.of(limit)).stream()
                .map(review -> new PendingReview(
                        review.getId(), review.getText(), review.getLanguage(), review.getAnalysisAttempts()))
                .toList();
    }

    @Transactional
    public void save(Long reviewId, String modelVersion, AnalyzeResponse.Result result) {
        Review review = reviews.findById(reviewId).orElseThrow();
        if (!analyses.existsByReviewIdAndModelVersion(reviewId, modelVersion)) {
            Analysis analysis = new Analysis(review, modelVersion, result.overallPolarity());
            result.aspects().forEach(aspect ->
                    analysis.addAspect(aspect.code(), aspect.polarity(), aspect.confidence()));
            analyses.save(analysis);
        }
        if (review.getLanguage() == Language.UNCERTAIN && result.language() != null) {
            review.setLanguage(result.language());
        }
        review.setProcessingStatus(ProcessingStatus.ANALYZED);
    }

    /** After the last attempt the review gets the status "failed" and is not sent again. */
    @Transactional
    public void addFailedAttempt(Long reviewId) {
        Review review = reviews.findById(reviewId).orElseThrow();
        review.setAnalysisAttempts(review.getAnalysisAttempts() + 1);
        if (review.getAnalysisAttempts() >= MAX_ATTEMPTS) {
            review.setProcessingStatus(ProcessingStatus.FAILED);
        }
    }
}
