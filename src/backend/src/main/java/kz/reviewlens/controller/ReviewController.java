package kz.reviewlens.controller;

import kz.reviewlens.dto.ReviewFilter;
import kz.reviewlens.dto.ReviewPage;
import kz.reviewlens.security.CurrentUser;
import kz.reviewlens.service.ReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/reviews")
@PreAuthorize("hasAnyRole('OWNER', 'BRANCH_MANAGER')")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ReviewPage list(
            @AuthenticationPrincipal CurrentUser user,
            @ModelAttribute ReviewFilter filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reviewService.getPage(user, filter, page, size);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @AuthenticationPrincipal CurrentUser user, @ModelAttribute ReviewFilter filter) {
        String from = filter.from() == null ? "start" : filter.from().toString();
        String to = filter.to() == null ? "now" : filter.to().toString();
        return CsvResponse.of("reviews_" + from + "_" + to + ".csv", reviewService.exportCsv(user, filter));
    }
}
