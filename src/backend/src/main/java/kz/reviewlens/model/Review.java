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
import java.time.LocalDate;

@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id")
    private Source source;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    private String externalId;

    private String author;

    private LocalDate reviewDate;

    @Enumerated(EnumType.STRING)
    private Language language = Language.UNCERTAIN;

    private BigDecimal rating;

    private String text;

    private String contentHash;

    @Enumerated(EnumType.STRING)
    private ProcessingStatus processingStatus = ProcessingStatus.PENDING;

    private int analysisAttempts;

    protected Review() {
    }

    public Review(Source source, String externalId, LocalDate reviewDate, String text, String contentHash) {
        this.source = source;
        this.branch = source.getBranch();
        this.externalId = externalId;
        this.reviewDate = reviewDate;
        this.text = text;
        this.contentHash = contentHash;
    }

    public Long getId() {
        return id;
    }

    public Source getSource() {
        return source;
    }

    public Branch getBranch() {
        return branch;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public LocalDate getReviewDate() {
        return reviewDate;
    }

    public Language getLanguage() {
        return language;
    }

    public void setLanguage(Language language) {
        this.language = language;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public String getText() {
        return text;
    }

    public String getContentHash() {
        return contentHash;
    }

    public ProcessingStatus getProcessingStatus() {
        return processingStatus;
    }

    public void setProcessingStatus(ProcessingStatus processingStatus) {
        this.processingStatus = processingStatus;
    }

    public int getAnalysisAttempts() {
        return analysisAttempts;
    }

    public void setAnalysisAttempts(int analysisAttempts) {
        this.analysisAttempts = analysisAttempts;
    }
}
