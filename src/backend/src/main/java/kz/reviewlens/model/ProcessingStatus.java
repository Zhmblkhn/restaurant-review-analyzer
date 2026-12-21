package kz.reviewlens.model;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum ProcessingStatus {
    PENDING("pending"),
    ANALYZED("analyzed"),
    FAILED("failed"),
    SKIPPED("skipped");

    @EnumeratedValue
    private final String code;

    ProcessingStatus(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
