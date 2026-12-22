package kz.reviewlens.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import kz.reviewlens.dto.AspectAnalytics;
import kz.reviewlens.dto.AspectAnalytics.AspectStats;
import kz.reviewlens.dto.BranchAnalytics;
import kz.reviewlens.exception.InvalidRequestException;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Branch;
import kz.reviewlens.repository.AnalyticsRepository;
import kz.reviewlens.repository.AnalyticsRepository.AspectCount;
import kz.reviewlens.repository.AnalyticsRepository.Totals;
import kz.reviewlens.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final int MIN_COMPARED = 2;
    private static final int MAX_COMPARED = 10;

    private final AccessService access;
    private final AnalyticsRepository analytics;

    public AnalyticsService(AccessService access, AnalyticsRepository analytics) {
        this.access = access;
        this.analytics = analytics;
    }

    public AspectAnalytics getAspects(CurrentUser user, List<Long> branchIds, LocalDate from, LocalDate to) {
        Period.check(from, to);
        List<Long> selected = access.getSelectedBranches(user, branchIds).stream().map(Branch::getId).toList();
        return calculate(selected, from, to);
    }

    public List<BranchAnalytics> compare(CurrentUser user, List<Long> branchIds, LocalDate from, LocalDate to) {
        Period.check(from, to);
        List<Long> unique = branchIds.stream().distinct().toList();
        if (unique.size() < MIN_COMPARED || unique.size() > MAX_COMPARED) {
            throw new InvalidRequestException("Select from 2 to 10 different branches");
        }
        return access.getSelectedBranches(user, unique).stream()
                .map(branch -> new BranchAnalytics(
                        branch.getId(), branch.getName(), calculate(List.of(branch.getId()), from, to)))
                .toList();
    }

    private AspectAnalytics calculate(List<Long> branchIds, LocalDate from, LocalDate to) {
        Totals totals = new Totals(0, 0, null);
        List<AspectCount> counts = List.of();
        if (!branchIds.isEmpty()) {
            totals = analytics.getTotals(branchIds, from, to);
            counts = analytics.countAspects(branchIds, from, to);
        }
        Map<String, AspectCount> byCode =
                counts.stream().collect(Collectors.toMap(AspectCount::code, Function.identity()));
        int analyzed = totals.analyzedCount();
        List<AspectStats> aspects = Arrays.stream(AspectCode.values())
                .map(code -> toStats(code, byCode.get(code.getCode()), analyzed))
                .toList();
        return new AspectAnalytics(from, to, totals.reviewCount(), analyzed, totals.averageRating(), aspects);
    }

    private AspectStats toStats(AspectCode code, AspectCount count, int analyzed) {
        if (count == null) {
            return new AspectStats(code, 0, 0, 0, 0, share(0, analyzed), null);
        }
        int mentions = count.positive() + count.neutral() + count.negative();
        return new AspectStats(code, mentions, count.positive(), count.neutral(), count.negative(),
                share(mentions, analyzed), share(count.negative(), mentions));
    }

    /** Returns null instead of zero when there is nothing to divide by, "no data" is not "0 %". */
    private BigDecimal share(int part, int total) {
        if (total == 0) {
            return null;
        }
        return BigDecimal.valueOf(part).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP);
    }
}
