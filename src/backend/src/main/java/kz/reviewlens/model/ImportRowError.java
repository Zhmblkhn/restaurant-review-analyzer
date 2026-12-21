package kz.reviewlens.model;

import jakarta.persistence.Embeddable;

@Embeddable
public class ImportRowError {

    private int rowNumber;

    private String reason;

    protected ImportRowError() {
    }

    public ImportRowError(int rowNumber, String reason) {
        this.rowNumber = rowNumber;
        this.reason = reason;
    }

    public int getRowNumber() {
        return rowNumber;
    }

    public String getReason() {
        return reason;
    }
}
