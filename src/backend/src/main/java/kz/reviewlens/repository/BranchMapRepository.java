package kz.reviewlens.repository;

import java.util.Collection;
import java.util.List;
import kz.reviewlens.dto.MapBranchResponse;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class BranchMapRepository {

    private final JdbcClient jdbc;

    public BranchMapRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<MapBranchResponse> findPins(Collection<Long> branchIds) {
        if (branchIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                select b.id, b.name, b.address, b.latitude, b.longitude,
                       count(r.id) as review_count,
                       round(avg(r.rating), 2) as average_rating,
                       round(avg(case
                           when a.id is null then null
                           when exists (select 1 from aspect_results ar
                                        where ar.analysis_id = a.id and ar.polarity = 'negative') then 1
                           else 0
                       end), 4) as negative_share
                from branches b
                left join reviews r on r.branch_id = b.id
                left join current_analyses a on a.review_id = r.id
                where b.id in (:branchIds) and b.status = 'active' and b.latitude is not null
                group by b.id
                order by b.name
                """)
                .param("branchIds", branchIds)
                .query(MapBranchResponse.class)
                .list();
    }
}
