package kz.reviewlens.model;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum Role {
    OWNER("owner"),
    BRANCH_MANAGER("branch_manager"),
    ADMINISTRATOR("administrator");

    @EnumeratedValue
    private final String code;

    Role(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
