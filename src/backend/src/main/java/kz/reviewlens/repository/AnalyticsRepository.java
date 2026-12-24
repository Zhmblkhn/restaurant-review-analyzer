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

    /**
     * Tone of every review of the period. The model may leave overall_polarity empty, then the tone
     * comes from the aspects: more positive mentions give positive, more negative give negative,
     * an equal number gives neutral. A review without analysis or without aspects has no tone.
     */
    private static final String REVIEW_TONE = """
            with tone as (
                select r.review_date, r.rating, a.id as analysis_id,
                       coalesce(a.overall_polarity,
                                case when m.positive > m.negative then 'positive'
                                     when m.negative > m.positive then 'negative'
                                     when m.total > 0 then 'neutral' end) as polarity
                from reviews r
                left join current_analyses a on a.review_id = r.id
                left join lateral (
                    select count(*) filter (where ar.polarity = 'positive') as positive,
                           count(*) filter (where ar.polarity = 'negative') as negative,
                           count(*) as total
                    from aspect_results ar
                    where ar.analysis_id = a.id
                ) m on true
            """;

    /** The newest negative reviews of every aspect, at most perAspect for each. */
    public List<ExampleRow> findNegativeExamples(Collection<Long> branchIds, LocalDate from, LocalDate to,
                                                 int perAspect) {
        return jdbc.sql("""
                select * from (
                    select ar.aspect_code, r.id as review_id, r.review_date, s.platform, r.rating, r.text,
                           row_number() over (partition by ar.aspect_code
                                              order by r.review_date desc, r.id desc) as place
                    from reviews r
                    join sources s on s.id = r.source_id
                    join current_analyses a on a.review_id = r.id
                    join aspect_results ar on ar.analysis_id = a.id and ar.polarity = 'negative'
                """ + PERIOD_FILTER + """
                      and r.text is not null
                ) examples
                where place <= :perAspect
                order by aspect_code, place
                """)
                .param("branchIds", branchIds).param("from", from).param("to", to).param("perAspect", perAspect)
                .query(ExampleRow.class)
                .list();
    }

    public ToneCount countTone(Collection<Long> branchIds, LocalDate from, LocalDate to) {
        return jdbc.sql(REVIEW_TONE + PERIOD_FILTER + """
                )
                select count(*) as review_count, count(analysis_id) as analyzed_count,
                       round(avg(rating), 2) as average_rating,
                       count(*) filter (where polarity = 'positive') as positive,
                       count(*) filter (where polarity = 'neutral') as neutral,
                       count(*) filter (where polarity = 'negative') as negative
                from tone
                """)
                .param("branchIds", branchIds).param("from", from).param("to", to)
                .query(ToneCount.class)
                .single();
    }

    public DateRange getDateRange(Collection<Long> branchIds) {
        return jdbc.sql("select min(review_date) as first, max(review_date) as last from reviews"
                        + " where branch_id in (:branchIds)")
                .param("branchIds", branchIds)
                .query(DateRange.class)
                .single();
    }

    /** One row for every day, week or month from from to to, a period without reviews has zeros. */
    public List<TrendRow> getTrend(Collection<Long> branchIds, LocalDate from, LocalDate to, String unit) {
        return jdbc.sql(REVIEW_TONE + PERIOD_FILTER + """
                ),
                periods as (
                    select cast(p as date) as period_start
                    from generate_series(date_trunc(:unit, cast(:from as date)),
                                         date_trunc(:unit, cast(:to as date)),
                                         cast('1 ' || :unit as interval)) p
                )
                select p.period_start, count(t.review_date) as review_count,
                       round(avg(t.rating), 2) as average_rating,
                       count(*) filter (where t.polarity = 'positive') as positive,
                       count(*) filter (where t.polarity = 'neutral') as neutral,
                       count(*) filter (where t.polarity = 'negative') as negative
                from periods p
                left join tone t on cast(date_trunc(:unit, t.review_date) as date) = p.period_start
                group by p.period_start
                order by p.period_start
                """)
                .param("branchIds", branchIds).param("from", from).param("to", to).param("unit", unit)
                .query(TrendRow.class)
                .list();
    }

    public record ToneCount(int reviewCount, int analyzedCount, BigDecimal averageRating,
                            int positive, int neutral, int negative) {
    }

    public record ExampleRow(String aspectCode, Long reviewId, LocalDate reviewDate, String platform,
                             BigDecimal rating, String text) {
    }

    public record DateRange(LocalDate first, LocalDate last) {
    }

    public record TrendRow(LocalDate periodStart, int reviewCount, BigDecimal averageRating,
                           int positive, int neutral, int negative) {
    }

    public record Totals(int reviewCount, int analyzedCount, BigDecimal averageRating) {
    }

    public record AspectCount(String code, int positive, int neutral, int negative) {
    }
}
