package kz.reviewlens.model;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum BranchStatus {
    ACTIVE("active"),
    ARCHIVED("archived");

    @EnumeratedValue
    private final String code;

    BranchStatus(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
