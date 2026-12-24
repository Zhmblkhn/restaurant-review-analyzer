package kz.reviewlens.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import kz.reviewlens.dto.BranchReport;
import kz.reviewlens.dto.SentimentSummary;
import kz.reviewlens.dto.SentimentTrend;
import kz.reviewlens.dto.TrendInterval;
import kz.reviewlens.dto.WeakPoint;
import kz.reviewlens.model.Branch;
import kz.reviewlens.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final int EXAMPLES_PER_ASPECT = 3;
    private static final long MAX_DAYS_BY_DAY = 62;
    private static final long MAX_DAYS_BY_WEEK = 366;

    private final AccessService access;
    private final AnalyticsService analytics;

    public ReportService(AccessService access, AnalyticsService analytics) {
        this.access = access;
        this.analytics = analytics;
    }

    /** All parts are read in one transaction, so they are counted from the same reviews. */
    public BranchReport getBranchReport(CurrentUser user, Long branchId, LocalDate from, LocalDate to) {
        Period.check(from, to);
        Branch branch = access.getVisibleBranch(user, branchId);
        List<Long> ids = List.of(branchId);
        SentimentSummary summary = analytics.getSummary(user, ids, from, to);
        SentimentTrend trend = analytics.getTrend(user, ids, from, to, chooseInterval(from, to));
        List<WeakPoint> weakPoints = analytics.getWeakPoints(user, ids, from, to, EXAMPLES_PER_ASPECT);
        return new BranchReport(
                new BranchReport.ReportBranch(branch.getId(), branch.getExternalCode(), branch.getName(),
                        branch.getAddress()),
                from, to, Instant.now(), summary, trend, weakPoints);
    }

    /** Days for a month or two, weeks up to a year, months for longer or unknown periods. */
    static TrendInterval chooseInterval(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            return TrendInterval.MONTH;
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days <= MAX_DAYS_BY_DAY) {
            return TrendInterval.DAY;
        }
        return days <= MAX_DAYS_BY_WEEK ? TrendInterval.WEEK : TrendInterval.MONTH;
    }
}
