package kz.reviewlens.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "aspect_results")
public class AspectResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id")
    private Analysis analysis;

    @Enumerated(EnumType.STRING)
    private AspectCode aspectCode;

    @Enumerated(EnumType.STRING)
    private Polarity polarity;

    private BigDecimal confidence;

    protected AspectResult() {
    }

    public AspectResult(Analysis analysis, AspectCode aspectCode, Polarity polarity, BigDecimal confidence) {
        this.analysis = analysis;
        this.aspectCode = aspectCode;
        this.polarity = polarity;
        this.confidence = confidence;
    }

    public Long getId() {
        return id;
    }

    public Analysis getAnalysis() {
        return analysis;
    }

    public AspectCode getAspectCode() {
        return aspectCode;
    }

    public Polarity getPolarity() {
        return polarity;
    }

    public BigDecimal getConfidence() {
        return confidence;
    }
}
