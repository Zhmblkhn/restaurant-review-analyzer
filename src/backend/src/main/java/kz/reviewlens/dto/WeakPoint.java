package kz.reviewlens.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Platform;

/**
 * An aspect of the branch with its counts and the newest negative reviews about it.
 * fewMentions warns that the share is counted from less than 5 mentions and may be random.
 */
public record WeakPoint(
        AspectCode code,
        int mentions,
        int positive,
        int neutral,
        int negative,
        BigDecimal negativeShare,
        boolean fewMentions,
        List<Example> examples) {

    public record Example(Long reviewId, LocalDate reviewDate, Platform platform, BigDecimal rating, String text) {
    }
}
