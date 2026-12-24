package kz.reviewlens.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "analyses")
public class Analysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id")
    private Review review;

    private String modelVersion;

    @Enumerated(EnumType.STRING)
    private Polarity overallPolarity;

    private Instant processedAt = Instant.now();

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL)
    private List<AspectResult> aspects = new ArrayList<>();

    protected Analysis() {
    }

    public Analysis(Review review, String modelVersion, Polarity overallPolarity) {
        this.review = review;
        this.modelVersion = modelVersion;
        this.overallPolarity = overallPolarity;
    }

    public Long getId() {
        return id;
    }

    public Review getReview() {
        return review;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public Polarity getOverallPolarity() {
        return overallPolarity;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public List<AspectResult> getAspects() {
        return aspects;
    }

    public void addAspect(AspectCode code, Polarity polarity, BigDecimal confidence) {
        aspects.add(new AspectResult(this, code, polarity, confidence));
    }
}
