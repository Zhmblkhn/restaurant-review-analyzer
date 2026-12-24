package kz.reviewlens.importer;

import kz.reviewlens.model.ProcessingStatus;
import kz.reviewlens.model.Source;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Saves imported reviews. Duplicates are found by the unique indexes of the table. */
@Repository
public class ReviewWriter {

    private static final String INSERT = """
            insert into reviews (source_id, branch_id, external_id, author, review_date, language, rating, text,
                                 content_hash, processing_status, import_job_id)
            values (:sourceId, :branchId, :externalId, :author, :date, :language, :rating, :text, :hash, :status,
                    :jobId)
            on conflict do nothing
            """;

    private final JdbcClient jdbc;

    public ReviewWriter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Returns false if this review is already saved. */
    public boolean save(ReviewRow row, Source source, Long jobId) {
        Long branchId = source.getBranch().getId();
        ProcessingStatus status = row.text().isEmpty() ? ProcessingStatus.SKIPPED : ProcessingStatus.PENDING;
        return jdbc.sql(INSERT)
                .param("sourceId", source.getId())
                .param("branchId", branchId)
                .param("externalId", row.externalId())
                .param("author", row.author())
                .param("date", row.date())
                .param("language", row.language().getCode())
                .param("rating", row.rating())
                .param("text", row.text())
                .param("hash", ContentHash.of(row.text(), row.date(), branchId))
                .param("status", status.getCode())
                .param("jobId", jobId)
                .update() == 1;
    }
}
