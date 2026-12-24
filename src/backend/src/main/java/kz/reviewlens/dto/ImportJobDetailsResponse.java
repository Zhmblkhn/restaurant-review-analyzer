package kz.reviewlens.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.util.List;
import kz.reviewlens.model.ImportJob;

public record ImportJobDetailsResponse(@JsonUnwrapped ImportJobResponse job, List<RowError> errors) {

    public record RowError(int rowNumber, String reason) {
    }

    public static ImportJobDetailsResponse from(ImportJob job, AnalysisProgress analysis) {
        List<RowError> errors = job.getErrors().stream()
                .map(error -> new RowError(error.getRowNumber(), error.getReason()))
                .toList();
        return new ImportJobDetailsResponse(ImportJobResponse.from(job, analysis), errors);
    }
}
