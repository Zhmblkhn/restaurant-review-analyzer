package kz.reviewlens.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import kz.reviewlens.model.Analysis;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Organization;
import kz.reviewlens.model.Platform;
import kz.reviewlens.model.Polarity;
import kz.reviewlens.model.ProcessingStatus;
import kz.reviewlens.model.Review;
import kz.reviewlens.model.Source;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@RepositoryTest
class ReviewRepositoryTest {

    private static final LocalDate DATE = LocalDate.of(2026, 10, 1);

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ReviewRepository reviews;

    @Autowired
    private AnalysisRepository analyses;

    private Source twoGis;
    private Source google;

    @BeforeEach
    void setUp() {
        Organization organization = new Organization("Dastarkhan");
        entityManager.persist(organization);
        Branch branch = new Branch(organization, "BR-1", "Saryarka", "Saryarka ave. 10");
        entityManager.persist(branch);
        twoGis = new Source(branch, Platform.TWO_GIS);
        google = new Source(branch, Platform.GOOGLE);
        entityManager.persist(twoGis);
        entityManager.persist(google);
    }

    @Test
    void savesMixedLanguageReview() {
        Review review = new Review(twoGis, "r-1", DATE, "Тамақ өте дәмді, но ждали долго", "hash-1");
        review.setLanguage(Language.MIXED_RU_KK);
        review.setRating(new BigDecimal("4"));
        reviews.saveAndFlush(review);
        entityManager.clear();

        Review saved = reviews.findById(review.getId()).orElseThrow();

        assertThat(saved.getText()).isEqualTo("Тамақ өте дәмді, но ждали долго");
        assertThat(saved.getLanguage()).isEqualTo(Language.MIXED_RU_KK);
        assertThat(saved.getProcessingStatus()).isEqualTo(ProcessingStatus.PENDING);
        assertThat(saved.getSource().getPlatform()).isEqualTo(Platform.TWO_GIS);
    }

    @Test
    void sameExternalReviewCannotBeSavedTwice() {
        reviews.saveAndFlush(new Review(twoGis, "r-1", DATE, "Вкусно", "hash-1"));

        assertThatThrownBy(() -> reviews.saveAndFlush(new Review(twoGis, "r-1", DATE, "Другой текст", "hash-2")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sameExternalIdIsAllowedOnAnotherPlatform() {
        reviews.saveAndFlush(new Review(twoGis, "r-1", DATE, "Вкусно", "hash-1"));
        reviews.saveAndFlush(new Review(google, "r-1", DATE, "Вкусно", "hash-1"));

        assertThat(reviews.count()).isEqualTo(2);
    }

    @Test
    void sameContentWithoutExternalIdCannotBeSavedTwice() {
        reviews.saveAndFlush(new Review(twoGis, null, DATE, "Вкусно", "hash-1"));

        assertThatThrownBy(() -> reviews.saveAndFlush(new Review(twoGis, null, DATE, "Вкусно", "hash-1")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void storesAnalysisWithAspects() {
        Review review = reviews.save(new Review(twoGis, "r-1", DATE, "Вкусно, но долго", "hash-1"));
        Analysis analysis = new Analysis(review, "tfidf-1", null);
        analysis.addAspect(AspectCode.FOOD, Polarity.POSITIVE, new BigDecimal("0.910"));
        analysis.addAspect(AspectCode.SPEED, Polarity.NEGATIVE, new BigDecimal("0.860"));
        analyses.saveAndFlush(analysis);
        entityManager.clear();

        Analysis saved = analyses.findById(analysis.getId()).orElseThrow();

        assertThat(saved.getAspects())
                .extracting("aspectCode", "polarity")
                .containsExactlyInAnyOrder(
                        tuple(AspectCode.FOOD, Polarity.POSITIVE),
                        tuple(AspectCode.SPEED, Polarity.NEGATIVE));
    }
}
