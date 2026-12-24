package kz.reviewlens.dto;

import com.fasterxml.jackson.annotation.JsonValue;

public enum TrendInterval {
    DAY("day", 400),
    WEEK("week", 260),
    MONTH("month", 120);

    private final String code;
    private final int maxPoints;

    TrendInterval(String code, int maxPoints) {
        this.code = code;
        this.maxPoints = maxPoints;
    }

    @JsonValue
    public String getCode() {
        return code;
    }

    /** A chart with more points is unreadable and the query gets slow. */
    public int getMaxPoints() {
        return maxPoints;
    }
}
