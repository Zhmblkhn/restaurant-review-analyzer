package kz.reviewlens.model;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum Language {
    RU("ru"),
    KK("kk"),
    MIXED_RU_KK("mixed_ru_kk"),
    UNCERTAIN("uncertain");

    @EnumeratedValue
    private final String code;

    Language(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
