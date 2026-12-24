package kz.reviewlens.dto;

import java.time.Instant;
import kz.reviewlens.model.ImportJob;
import kz.reviewlens.model.ImportStatus;

public record ImportJobResponse(
        Long id,
        Long branchId,
        String fileName,
        ImportStatus status,
        int total,
        int accepted,
        int duplicates,
        int rejected,
        String failureReason,
        Instant createdAt,
        Instant finishedAt,
        AnalysisProgress analysis) {

    /** analysis is null until the job is finished, before that its reviews are not saved yet. */
    public static ImportJobResponse from(ImportJob job, AnalysisProgress analysis) {
        return new ImportJobResponse(job.getId(), job.getBranch().getId(), job.getFileName(), job.getStatus(),
                job.getTotal(), job.getAccepted(), job.getDuplicates(), job.getRejected(), job.getFailureReason(),
                job.getCreatedAt(), job.getFinishedAt(), analysis);
    }
}
