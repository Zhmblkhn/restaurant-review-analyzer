package kz.reviewlens.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsRepository {

    private static final String PERIOD_FILTER = """
            where r.branch_id in (:branchIds)
              and r.review_date between coalesce(cast(:from as date), '-infinity')
                                    and coalesce(cast(:to as date), 'infinity')
            """;

    private final JdbcClient jdbc;

    public AnalyticsRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Totals getTotals(Collection<Long> branchIds, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                select count(*) as review_count, count(a.id) as analyzed_count,
                       round(avg(r.rating), 2) as average_rating
                from reviews r
                left join current_analyses a on a.review_id = r.id
                """ + PERIOD_FILTER)
                .param("branchIds", branchIds).param("from", from).param("to", to)
                .query(Totals.class)
                .single();
    }

    public List<AspectCount> countAspects(Collection<Long> branchIds, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                select ar.aspect_code as code,
                       count(*) filter (where ar.polarity = 'positive') as positive,
                       count(*) filter (where ar.polarity = 'neutral') as neutral,
                       count(*) filter (where ar.polarity = 'negative') as negative
                from reviews r
                join current_analyses a on a.review_id = r.id
                join aspect_results ar on ar.analysis_id = a.id
                """ + PERIOD_FILTER + " group by ar.aspect_code")
                .param("branchIds", branchIds).param("from", from).param("to", to)
                .query(AspectCount.class)
                .list();
    }

    public record Totals(int reviewCount, int analyzedCount, BigDecimal averageRating) {
    }

    public record AspectCount(String code, int positive, int neutral, int negative) {
    }
}
