package kz.reviewlens.model;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum Platform {
    TWO_GIS("2gis"),
    GOOGLE("google"),
    DATASET("dataset"),
    OTHER("other");

    @EnumeratedValue
    private final String code;

    Platform(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
