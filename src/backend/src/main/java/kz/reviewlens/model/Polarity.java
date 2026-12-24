package kz.reviewlens.model;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum Polarity {
    POSITIVE("positive"),
    NEUTRAL("neutral"),
    NEGATIVE("negative");

    @EnumeratedValue
    private final String code;

    Polarity(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
