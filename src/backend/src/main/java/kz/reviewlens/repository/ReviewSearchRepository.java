package kz.reviewlens.repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import kz.reviewlens.dto.ReviewFilter;
import kz.reviewlens.dto.ReviewResponse;
import kz.reviewlens.dto.ReviewResponse.Aspect;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Platform;
import kz.reviewlens.model.Polarity;
import kz.reviewlens.model.ProcessingStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Search with optional filters. Values are always passed as parameters, only fixed text is added to the SQL. */
@Repository
public class ReviewSearchRepository {

    private static final TypeReference<List<Aspect>> ASPECT_LIST = new TypeReference<>() {
    };

    private final JdbcClient jdbc;
    private final JsonMapper json;

    public ReviewSearchRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public long count(Collection<Long> branchIds, ReviewFilter filter) {
        Map<String, Object> params = new HashMap<>();
        String where = buildWhere(branchIds, filter, params);
        return jdbc.sql("select count(*) from reviews r join sources s on s.id = r.source_id" + where)
                .params(params)
                .query(Long.class)
                .single();
    }

    public List<ReviewResponse> find(Collection<Long> branchIds, ReviewFilter filter, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        String where = buildWhere(branchIds, filter, params);
        params.put("limit", size);
        params.put("offset", (long) page * size);
        return query(where + " order by r.review_date desc, r.id desc limit :limit offset :offset", params);
    }

    public List<ReviewResponse> findAll(Collection<Long> branchIds, ReviewFilter filter) {
        Map<String, Object> params = new HashMap<>();
        String where = buildWhere(branchIds, filter, params);
        return query(where + " order by r.review_date desc, r.id desc", params);
    }

    private List<ReviewResponse> query(String whereAndOrder, Map<String, Object> params) {
        return jdbc.sql("""
                select r.*, s.platform, a.model_version, a.overall_polarity,
                       (select json_agg(json_build_object(
                                   'code', ar.aspect_code, 'polarity', ar.polarity, 'confidence', ar.confidence)
                                   order by ar.id)
                        from aspect_results ar where ar.analysis_id = a.id) as aspects
                from reviews r
                join sources s on s.id = r.source_id
                left join current_analyses a on a.review_id = r.id
                """ + whereAndOrder)
                .params(params)
                .query((row, index) -> mapReview(row))
                .list();
    }

    private String buildWhere(Collection<Long> branchIds, ReviewFilter filter, Map<String, Object> params) {
        List<String> conditions = new ArrayList<>();
        conditions.add("r.branch_id in (:branchIds)");
        params.put("branchIds", branchIds);
        if (filter.from() != null) {
            conditions.add("r.review_date >= :from");
            params.put("from", filter.from());
        }
        if (filter.to() != null) {
            conditions.add("r.review_date <= :to");
            params.put("to", filter.to());
        }
        if (filter.language() != null) {
            conditions.add("r.language = :language");
            params.put("language", filter.language().getCode());
        }
        if (filter.platform() != null) {
            conditions.add("s.platform = :platform");
            params.put("platform", filter.platform().getCode());
        }
        if (filter.aspect() != null || filter.polarity() != null) {
            String aspectConditions = "";
            if (filter.aspect() != null) {
                aspectConditions += " and ar.aspect_code = :aspect";
                params.put("aspect", filter.aspect().getCode());
            }
            if (filter.polarity() != null) {
                aspectConditions += " and ar.polarity = :polarity";
                params.put("polarity", filter.polarity().getCode());
            }
            conditions.add("""
                    r.id in (select ca.review_id from current_analyses ca
                             join aspect_results ar on ar.analysis_id = ca.id where true%s)
                    """.formatted(aspectConditions));
        }
        return " where " + String.join(" and ", conditions);
    }

    private ReviewResponse mapReview(ResultSet row) throws SQLException {
        String aspects = row.getString("aspects");
        return new ReviewResponse(
                row.getLong("id"),
                row.getLong("branch_id"),
                read(row, "platform", Platform.class),
                row.getString("external_id"),
                row.getString("author"),
                row.getObject("review_date", LocalDate.class),
                read(row, "language", Language.class),
                row.getObject("rating", BigDecimal.class),
                row.getString("text"),
                read(row, "processing_status", ProcessingStatus.class),
                row.getString("model_version"),
                read(row, "overall_polarity", Polarity.class),
                aspects == null ? List.of() : json.readValue(aspects, ASPECT_LIST));
    }

    /** Codes in the database are the same as in JSON. */
    private <T> T read(ResultSet row, String column, Class<T> type) throws SQLException {
        return json.convertValue(row.getString(column), type);
    }
}
