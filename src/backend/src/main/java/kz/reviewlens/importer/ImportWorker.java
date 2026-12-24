package kz.reviewlens.importer;

import kz.reviewlens.exception.InvalidRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs queued imports one by one. Made for a single backend instance. */
@Component
public class ImportWorker {

    private static final Logger LOG = LoggerFactory.getLogger(ImportWorker.class);

    private final ImportQueue queue;
    private final ImportJobProcessor processor;

    public ImportWorker(ImportQueue queue, ImportJobProcessor processor) {
        this.queue = queue;
        this.processor = processor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void requeueInterrupted() {
        int count = queue.requeueInterrupted();
        if (count > 0) {
            LOG.info("{} interrupted import jobs are queued again", count);
        }
    }

    @Scheduled(fixedDelayString = "${reviewlens.import.poll-delay}")
    public void processQueue() {
        queue.takeNext().ifPresent(this::process);
    }

    private void process(Long jobId) {
        try {
            processor.process(jobId);
            LOG.info("Import job {} is finished", jobId);
        } catch (InvalidRequestException e) {
            processor.fail(jobId, e.getMessage());
        } catch (RuntimeException e) {
            LOG.error("Import job {} failed", jobId, e);
            processor.fail(jobId, "Unexpected error, nothing was imported. Try to upload the file again");
        }
    }
}
