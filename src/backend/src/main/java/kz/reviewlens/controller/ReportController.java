package kz.reviewlens.controller;

import java.time.LocalDate;
import kz.reviewlens.dto.BranchReport;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/v1/branches/{id}/report")
    @PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
    public BranchReport branchReport(
            @AuthenticationPrincipal CurrentUser user,
            @PathVariable Long id,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return reportService.getBranchReport(user, id, from, to);
    }
}
