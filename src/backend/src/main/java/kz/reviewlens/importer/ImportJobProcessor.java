package kz.reviewlens.importer;

import kz.reviewlens.model.ImportJob;
import kz.reviewlens.repository.ImportJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportJobProcessor {

    private final ImportJobRepository jobs;
    private final ImportQueue queue;
    private final ReviewImporter importer;

    public ImportJobProcessor(ImportJobRepository jobs, ImportQueue queue, ReviewImporter importer) {
        this.jobs = jobs;
        this.queue = queue;
        this.importer = importer;
    }

    /** Reviews and the job result are saved in one transaction: either everything or nothing. */
    @Transactional
    public void process(Long jobId) {
        ImportJob job = jobs.findById(jobId).orElseThrow();
        ImportResult result = importer.importFile(job.getBranch(), jobId, queue.getFile(jobId));
        job.complete(result.accepted(), result.duplicates(), result.errors());
        queue.deleteFile(jobId);
    }

    @Transactional
    public void fail(Long jobId, String reason) {
        jobs.findById(jobId).orElseThrow().fail(reason);
        queue.deleteFile(jobId);
    }
}
