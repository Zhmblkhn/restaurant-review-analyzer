package kz.reviewlens.importer;

import java.util.List;

/** Column names from docs/csv-format.md. */
final class CsvColumn {

    static final String BRANCH = "branch_external_id";
    static final String PLATFORM = "source_platform";
    static final String EXTERNAL_ID = "review_external_id";
    static final String DATE = "review_date";
    static final String TEXT = "text";
    static final String RATING = "rating";
    static final String LANGUAGE = "language";
    static final String AUTHOR = "author";

    static final List<String> REQUIRED = List.of(BRANCH, PLATFORM, DATE, TEXT);
    static final List<String> ALL =
            List.of(BRANCH, PLATFORM, EXTERNAL_ID, DATE, TEXT, RATING, LANGUAGE, AUTHOR);

    private CsvColumn() {
    }
}
