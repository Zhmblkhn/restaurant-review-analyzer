package kz.reviewlens.controller;

import java.time.LocalDate;
import java.util.List;
import kz.reviewlens.dto.AspectAnalytics;
import kz.reviewlens.dto.BranchAnalytics;
import kz.reviewlens.dto.SentimentSummary;
import kz.reviewlens.dto.SentimentTrend;
import kz.reviewlens.dto.TrendInterval;
import kz.reviewlens.dto.WeakPoint;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.service.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/aspects")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public AspectAnalytics aspects(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(name = "branch_id", required = false) List<Long> branchIds,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return analyticsService.getAspects(user, branchIds, from, to);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public SentimentSummary summary(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(name = "branch_id", required = false) List<Long> branchIds,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return analyticsService.getSummary(user, branchIds, from, to);
    }

    @GetMapping("/trend")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public SentimentTrend trend(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(name = "branch_id", required = false) List<Long> branchIds,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "week") TrendInterval interval) {
        return analyticsService.getTrend(user, branchIds, from, to, interval);
    }

    @GetMapping("/weak-points")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public List<WeakPoint> weakPoints(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam(name = "branch_id", required = false) List<Long> branchIds,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "3") int examples) {
        return analyticsService.getWeakPoints(user, branchIds, from, to, examples);
    }

    @GetMapping("/compare")
    @PreAuthorize("hasRole('OWNER')")
    public List<BranchAnalytics> compare(
            @AuthenticationPrincipal CurrentUser user,
            @RequestParam("branch_id") List<Long> branchIds,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return analyticsService.compare(user, branchIds, from, to);
    }
}
