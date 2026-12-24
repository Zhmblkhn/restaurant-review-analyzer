package kz.reviewlens.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import kz.reviewlens.dto.AspectAnalytics;
import kz.reviewlens.dto.AspectAnalytics.AspectStats;
import kz.reviewlens.dto.BranchAnalytics;
import kz.reviewlens.dto.SentimentSummary;
import kz.reviewlens.dto.SentimentTrend;
import kz.reviewlens.dto.TrendInterval;
import kz.reviewlens.dto.WeakPoint;
import kz.reviewlens.exception.InvalidRequestException;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.Platform;
import kz.reviewlens.repository.AnalyticsRepository;
import kz.reviewlens.repository.AnalyticsRepository.AspectCount;
import kz.reviewlens.repository.AnalyticsRepository.DateRange;
import kz.reviewlens.repository.AnalyticsRepository.ExampleRow;
import kz.reviewlens.repository.AnalyticsRepository.ToneCount;
import kz.reviewlens.repository.AnalyticsRepository.Totals;
import kz.reviewlens.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final int MIN_COMPARED = 2;
    private static final int MAX_COMPARED = 10;
    private static final int MAX_EXAMPLES = 10;
    private static final int FEW_MENTIONS = 5;
    private static final Map<String, AspectCode> ASPECTS = Arrays.stream(AspectCode.values())
            .collect(Collectors.toMap(AspectCode::getCode, Function.identity()));
    private static final Map<String, Platform> PLATFORMS = Arrays.stream(Platform.values())
            .collect(Collectors.toMap(Platform::getCode, Function.identity()));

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

    public SentimentSummary getSummary(CurrentUser user, List<Long> branchIds, LocalDate from, LocalDate to) {
        Period.check(from, to);
        List<Long> selected = access.getSelectedBranches(user, branchIds).stream().map(Branch::getId).toList();
        ToneCount tone = selected.isEmpty()
                ? new ToneCount(0, 0, null, 0, 0, 0)
                : analytics.countTone(selected, from, to);
        int withTone = tone.positive() + tone.neutral() + tone.negative();
        return new SentimentSummary(from, to, tone.reviewCount(), tone.analyzedCount(), tone.averageRating(),
                tone.positive(), tone.neutral(), tone.negative(),
                share(tone.positive(), withTone), share(tone.neutral(), withTone), share(tone.negative(), withTone));
    }

    /**
     * Without from or to the trend starts at the first review and ends at the last one,
     * so a new chain does not get a chart of empty years.
     */
    public SentimentTrend getTrend(CurrentUser user, List<Long> branchIds, LocalDate from, LocalDate to,
                                   TrendInterval interval) {
        Period.check(from, to);
        List<Long> selected = access.getSelectedBranches(user, branchIds).stream().map(Branch::getId).toList();
        if (selected.isEmpty()) {
            return new SentimentTrend(from, to, interval, List.of());
        }
        if (from == null || to == null) {
            DateRange range = analytics.getDateRange(selected);
            if (range.first() == null) {
                return new SentimentTrend(from, to, interval, List.of());
            }
            from = from == null ? range.first() : from;
            to = to == null ? range.last() : to;
            if (from.isAfter(to)) {
                return new SentimentTrend(from, to, interval, List.of());
            }
        }
        if (countPoints(from, to, interval) > interval.getMaxPoints()) {
            throw new InvalidRequestException("The period is too long for interval " + interval.getCode()
                    + ", choose a longer interval or a shorter period");
        }
        List<SentimentTrend.Point> points = analytics.getTrend(selected, from, to, interval.getCode()).stream()
                .map(row -> new SentimentTrend.Point(row.periodStart(), row.reviewCount(), row.averageRating(),
                        row.positive(), row.neutral(), row.negative()))
                .toList();
        return new SentimentTrend(from, to, interval, points);
    }

    private long countPoints(LocalDate from, LocalDate to, TrendInterval interval) {
        return switch (interval) {
            case DAY -> ChronoUnit.DAYS.between(from, to) + 1;
            case WEEK -> ChronoUnit.WEEKS.between(from, to) + 2;
            case MONTH -> ChronoUnit.MONTHS.between(from.withDayOfMonth(1), to.withDayOfMonth(1)) + 1;
        };
    }

    /**
     * Aspects from the weakest to the strongest: by the share of negative mentions, then by their number.
     * Aspects without mentions are left out, there is nothing to say about them.
     */
    public List<WeakPoint> getWeakPoints(CurrentUser user, List<Long> branchIds, LocalDate from, LocalDate to,
                                         int examples) {
        Period.check(from, to);
        if (examples < 0 || examples > MAX_EXAMPLES) {
            throw new InvalidRequestException("examples must be from 0 to " + MAX_EXAMPLES);
        }
        List<Long> selected = access.getSelectedBranches(user, branchIds).stream().map(Branch::getId).toList();
        if (selected.isEmpty()) {
            return List.of();
        }
        Map<String, List<WeakPoint.Example>> examplesByCode = examples == 0
                ? Map.of()
                : analytics.findNegativeExamples(selected, from, to, examples).stream()
                        .collect(Collectors.groupingBy(ExampleRow::aspectCode, Collectors.mapping(
                                row -> new WeakPoint.Example(row.reviewId(), row.reviewDate(),
                                        PLATFORMS.get(row.platform()), row.rating(), row.text()),
                                Collectors.toList())));
        return analytics.countAspects(selected, from, to).stream()
                .map(count -> {
                    int mentions = count.positive() + count.neutral() + count.negative();
                    return new WeakPoint(ASPECTS.get(count.code()), mentions, count.positive(),
                            count.neutral(), count.negative(), share(count.negative(), mentions),
                            mentions < FEW_MENTIONS, examplesByCode.getOrDefault(count.code(), List.of()));
                })
                .sorted(Comparator.comparing(WeakPoint::negativeShare).reversed()
                        .thenComparing(Comparator.comparingInt(WeakPoint::negative).reversed())
                        .thenComparing(point -> point.code().ordinal()))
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
