package kz.reviewlens.analysis;

import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;

/** Sends new reviews to the ML service. Import does not depend on it: reviews just wait in the table. */
@Component
public class AnalysisWorker {

    private static final Logger LOG = LoggerFactory.getLogger(AnalysisWorker.class);
    private static final int BATCH_SIZE = 16;

    private final AnalysisStore store;
    private final MlClient client;
    private boolean serviceAvailable = true;

    public AnalysisWorker(AnalysisStore store, MlClient client) {
        this.store = store;
        this.client = client;
    }

    @Scheduled(fixedDelayString = "${reviewlens.ml.poll-delay}")
    public void processPending() {
        while (processBatch()) {
            LOG.debug("Batch is processed");
        }
    }

    /** Returns false when there is nothing to do or the ML service is down. */
    boolean processBatch() {
        List<PendingReview> batch = store.getPending(BATCH_SIZE);
        if (batch.isEmpty()) {
            return false;
        }
        if (batch.getFirst().attempts() > 0) {
            // one bad review must not spoil the others, so failed ones are repeated separately
            batch = batch.subList(0, 1);
        }

        AnalyzeResponse response;
        try {
            response = client.analyze(batch.stream()
                    .map(review -> new AnalyzeRequest.Item(review.id().toString(), review.text(), review.language()))
                    .toList());
        } catch (RuntimeException e) {
            if (isConnectionError(e)) {
                // not the fault of the reviews, attempts are not counted
                if (serviceAvailable) {
                    LOG.warn("ML service is not available, reviews will wait");
                }
                serviceAvailable = false;
                return false;
            }
            LOG.warn("ML service could not analyze {} reviews: {}", batch.size(), e.getClass().getSimpleName());
            batch.forEach(review -> store.addFailedAttempt(review.id()));
            return true;
        }
        serviceAvailable = true;
        saveResults(batch, response);
        return true;
    }

    private void saveResults(List<PendingReview> batch, AnalyzeResponse response) {
        Map<String, AnalyzeResponse.Result> results = new HashMap<>();
        if (response != null && StringUtils.hasText(response.modelVersion()) && response.results() != null) {
            response.results().forEach(result -> results.put(result.id(), result));
        }
        for (PendingReview review : batch) {
            AnalyzeResponse.Result result = results.get(review.id().toString());
            if (result == null || result.aspects() == null) {
                LOG.warn("ML service returned no result for review {}", review.id());
                store.addFailedAttempt(review.id());
                continue;
            }
            try {
                store.save(review.id(), response.modelVersion(), result);
            } catch (RuntimeException e) {
                LOG.warn("Wrong result for review {}: {}", review.id(), e.getClass().getSimpleName());
                store.addFailedAttempt(review.id());
            }
        }
    }

    private boolean isConnectionError(RuntimeException e) {
        Throwable cause = NestedExceptionUtils.getMostSpecificCause(e);
        return e instanceof ResourceAccessException
                && (e.getCause() instanceof ConnectException
                || e.getCause() instanceof HttpConnectTimeoutException
                || cause instanceof ConnectException);
    }
}
