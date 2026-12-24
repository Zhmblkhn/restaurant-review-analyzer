package kz.reviewlens.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Tone of the reviews of a period. Shares are counted from the reviews that have a tone,
 * so pending reviews do not make the result look better or worse.
 */
public record SentimentSummary(
        LocalDate from,
        LocalDate to,
        int reviewCount,
        int analyzedCount,
        BigDecimal averageRating,
        int positive,
        int neutral,
        int negative,
        BigDecimal positiveShare,
        BigDecimal neutralShare,
        BigDecimal negativeShare) {
}
