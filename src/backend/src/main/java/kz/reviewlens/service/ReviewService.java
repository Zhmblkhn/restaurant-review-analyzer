package kz.reviewlens.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import kz.reviewlens.dto.ReviewFilter;
import kz.reviewlens.dto.ReviewPage;
import kz.reviewlens.dto.ReviewResponse;
import kz.reviewlens.exception.InvalidRequestException;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Branch;
import kz.reviewlens.repository.ReviewSearchRepository;
import kz.reviewlens.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private static final int MAX_PAGE_SIZE = 100;

    private final AccessService access;
    private final ReviewSearchRepository reviews;

    public ReviewService(AccessService access, ReviewSearchRepository reviews) {
        this.access = access;
        this.reviews = reviews;
    }

    public ReviewPage getPage(CurrentUser user, ReviewFilter filter, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("page must be 0 or more, size must be from 1 to " + MAX_PAGE_SIZE);
        }
        List<Long> branchIds = getBranches(user, filter).stream().map(Branch::getId).toList();
        if (branchIds.isEmpty()) {
            return new ReviewPage(List.of(), page, size, 0);
        }
        return new ReviewPage(
                reviews.find(branchIds, filter, page, size), page, size, reviews.count(branchIds, filter));
    }

    public byte[] exportCsv(CurrentUser user, ReviewFilter filter) {
        Map<Long, Branch> branches = getBranches(user, filter).stream()
                .collect(Collectors.toMap(Branch::getId, Function.identity()));
        List<ReviewResponse> found = branches.isEmpty() ? List.of() : reviews.findAll(branches.keySet(), filter);

        List<String> header = new ArrayList<>(List.of("branch_external_id", "branch_name", "source_platform",
                "review_external_id", "review_date", "language", "rating", "text", "model_version"));
        for (AspectCode aspect : AspectCode.values()) {
            header.add(aspect.getCode());
        }
        List<List<Object>> rows = found.stream()
                .map(review -> toRow(review, branches.get(review.branchId())))
                .toList();
        return CsvWriter.write(header, rows);
    }

    private List<Object> toRow(ReviewResponse review, Branch branch) {
        List<Object> row = new ArrayList<>();
        row.add(branch.getExternalCode());
        row.add(branch.getName());
        row.add(review.platform().getCode());
        row.add(review.externalId());
        row.add(review.reviewDate());
        row.add(review.language().getCode());
        row.add(review.rating());
        row.add(review.text());
        row.add(review.modelVersion());
        for (AspectCode aspect : AspectCode.values()) {
            row.add(review.aspects().stream()
                    .filter(result -> result.code() == aspect)
                    .map(result -> result.polarity().getCode())
                    .findFirst()
                    .orElse(null));
        }
        return row;
    }

    private List<Branch> getBranches(CurrentUser user, ReviewFilter filter) {
        Period.check(filter.from(), filter.to());
        return access.getSelectedBranches(user, filter.branchIds());
    }
}
