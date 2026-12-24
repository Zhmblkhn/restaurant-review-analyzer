package kz.reviewlens.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "import_jobs")
public class ImportJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by")
    private User createdBy;

    private String fileName;

    @Enumerated(EnumType.STRING)
    private ImportStatus status = ImportStatus.QUEUED;

    private int total;

    private int accepted;

    private int duplicates;

    private int rejected;

    private String failureReason;

    private Instant createdAt = Instant.now();

    private Instant finishedAt;

    @ElementCollection
    @CollectionTable(name = "import_job_errors", joinColumns = @JoinColumn(name = "job_id"))
    @OrderBy("rowNumber")
    private List<ImportRowError> errors = new ArrayList<>();

    protected ImportJob() {
    }

    public ImportJob(Branch branch, User createdBy, String fileName) {
        this.branch = branch;
        this.createdBy = createdBy;
        this.fileName = fileName;
    }

    public Long getId() {
        return id;
    }

    public Branch getBranch() {
        return branch;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public String getFileName() {
        return fileName;
    }

    public ImportStatus getStatus() {
        return status;
    }

    public int getTotal() {
        return total;
    }

    public int getAccepted() {
        return accepted;
    }

    public int getDuplicates() {
        return duplicates;
    }

    public int getRejected() {
        return rejected;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public List<ImportRowError> getErrors() {
        return errors;
    }

    public void complete(int accepted, int duplicates, List<ImportRowError> errors) {
        this.accepted = accepted;
        this.duplicates = duplicates;
        this.rejected = errors.size();
        this.total = accepted + duplicates + rejected;
        this.errors.addAll(errors);
        this.status = errors.isEmpty() ? ImportStatus.COMPLETED : ImportStatus.COMPLETED_WITH_ERRORS;
        this.finishedAt = Instant.now();
    }

    public void fail(String reason) {
        this.status = ImportStatus.FAILED;
        this.failureReason = reason;
        this.finishedAt = Instant.now();
    }
}
