package kz.reviewlens.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import kz.reviewlens.model.AspectCode;

public record AspectAnalytics(
        LocalDate from,
        LocalDate to,
        int reviewCount,
        int analyzedCount,
        BigDecimal averageRating,
        List<AspectStats> aspects) {

    public record AspectStats(
            AspectCode code,
            int mentions,
            int positive,
            int neutral,
            int negative,
            BigDecimal mentionShare,
            BigDecimal negativeShare) {
    }
}
