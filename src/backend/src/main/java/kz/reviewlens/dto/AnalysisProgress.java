package kz.reviewlens.dto;

/**
 * Analysis of the reviews added by one import. Skipped reviews have no text and are not sent to the model.
 * finished is true when no review of the job waits for the model.
 */
public record AnalysisProgress(int pending, int analyzed, int failed, int skipped, boolean finished) {

    public static final AnalysisProgress EMPTY = new AnalysisProgress(0, 0, 0, 0, true);

    public static AnalysisProgress of(int pending, int analyzed, int failed, int skipped) {
        return new AnalysisProgress(pending, analyzed, failed, skipped, pending == 0);
    }
}
