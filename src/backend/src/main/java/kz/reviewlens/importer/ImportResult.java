package kz.reviewlens.importer;

import java.util.List;

public record ImportResult(int total, int accepted, int duplicates, int rejected, List<RowError> errors) {

    public record RowError(int rowNumber, String reason) {
    }
}
