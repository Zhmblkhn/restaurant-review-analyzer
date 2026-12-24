package kz.reviewlens.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SentimentTrend(LocalDate from, LocalDate to, TrendInterval interval, List<Point> points) {

    /** One day, week (from Monday) or month, starting at periodStart. */
    public record Point(
            LocalDate periodStart,
            int reviewCount,
            BigDecimal averageRating,
            int positive,
            int neutral,
            int negative) {
    }
}
