package kz.reviewlens.dto;

import java.time.LocalDate;
import java.util.List;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Platform;
import kz.reviewlens.model.Polarity;
import org.springframework.web.bind.annotation.BindParam;

/** Query parameters of the review list and export. Empty fields are not used. */
public record ReviewFilter(
        @BindParam("branch_id") List<Long> branchIds,
        LocalDate from,
        LocalDate to,
        Language language,
        Platform platform,
        AspectCode aspect,
        Polarity polarity) {
}
