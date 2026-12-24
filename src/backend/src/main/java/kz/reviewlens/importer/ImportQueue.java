package kz.reviewlens.importer;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The queue is the import_jobs table itself, so jobs are not lost after a restart. */
@Repository
public class ImportQueue {

    private final JdbcClient jdbc;

    public ImportQueue(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void addFile(Long jobId, byte[] content) {
        jdbc.sql("insert into import_files (job_id, content) values (?, ?)").params(jobId, content).update();
    }

    public byte[] getFile(Long jobId) {
        return (byte[]) jdbc.sql("select content from import_files where job_id = ?").param(jobId).query()
                .singleValue();
    }

    public void deleteFile(Long jobId) {
        jdbc.sql("delete from import_files where job_id = ?").param(jobId).update();
    }

    /** Takes the oldest queued job and marks it as running. */
    public Optional<Long> takeNext() {
        return jdbc.sql("""
                update import_jobs set status = 'running'
                where id = (
                    select id from import_jobs where status = 'queued'
                    order by id limit 1 for update skip locked
                )
                returning id
                """).query(Long.class).optional();
    }

    /** Jobs that were running when the application stopped start again. */
    public int requeueInterrupted() {
        return jdbc.sql("update import_jobs set status = 'queued' where status = 'running'").update();
    }
}
