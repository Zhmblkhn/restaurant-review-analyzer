package kz.reviewlens.model;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum AspectCode {
    FOOD("food"),
    SERVICE("service"),
    PRICE("price"),
    ATMOSPHERE("atmosphere"),
    CLEANLINESS("cleanliness"),
    SPEED("speed");

    @EnumeratedValue
    private final String code;

    AspectCode(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
