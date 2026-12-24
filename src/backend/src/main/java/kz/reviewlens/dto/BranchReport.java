package kz.reviewlens.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Everything a report of one branch needs, in one object.
 * The web page, CSV and the PDF of #67 are all made from it, so they always show the same numbers.
 */
public record BranchReport(
        ReportBranch branch,
        LocalDate from,
        LocalDate to,
        Instant generatedAt,
        SentimentSummary summary,
        SentimentTrend trend,
        List<WeakPoint> weakPoints) {

    public record ReportBranch(Long id, String externalCode, String name, String address) {
    }
}
