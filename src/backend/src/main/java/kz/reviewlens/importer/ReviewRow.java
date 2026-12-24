package kz.reviewlens.importer;

import java.math.BigDecimal;
import java.time.LocalDate;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Platform;

/** A valid row of the file. */
public record ReviewRow(
        Platform platform,
        String externalId,
        LocalDate date,
        String text,
        BigDecimal rating,
        Language language,
        String author) {
}
