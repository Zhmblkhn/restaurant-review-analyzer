package kz.reviewlens.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Platform;
import kz.reviewlens.model.Polarity;
import kz.reviewlens.model.ProcessingStatus;

public record ReviewResponse(
        Long id,
        Long branchId,
        Platform platform,
        String externalId,
        String author,
        LocalDate reviewDate,
        Language language,
        BigDecimal rating,
        String text,
        ProcessingStatus processingStatus,
        String modelVersion,
        Polarity overallPolarity,
        List<Aspect> aspects) {

    public record Aspect(AspectCode code, Polarity polarity, BigDecimal confidence) {
    }
}
