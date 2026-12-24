package kz.reviewlens.repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import kz.reviewlens.dto.AnalysisProgress;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ImportProgressRepository {

    private final JdbcClient jdbc;

    public ImportProgressRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Progress of every job of the list. A job without saved reviews is not in the map. */
    public Map<Long, AnalysisProgress> getProgress(Collection<Long> jobIds) {
        Map<Long, AnalysisProgress> progress = new HashMap<>();
        if (jobIds.isEmpty()) {
            return progress;
        }
        jdbc.sql("""
                select import_job_id,
                       count(*) filter (where processing_status = 'pending') as pending,
                       count(*) filter (where processing_status = 'analyzed') as analyzed,
                       count(*) filter (where processing_status = 'failed') as failed,
                       count(*) filter (where processing_status = 'skipped') as skipped
                from reviews
                where import_job_id in (:jobIds)
                group by import_job_id
                """)
                .param("jobIds", jobIds)
                .query((row, number) -> progress.put(row.getLong("import_job_id"), AnalysisProgress.of(
                        row.getInt("pending"), row.getInt("analyzed"), row.getInt("failed"), row.getInt("skipped"))))
                .list();
        return progress;
    }
}
