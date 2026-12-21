package kz.reviewlens.importer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Platform;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

/** Checks one row by the rules from docs/csv-format.md and collects all its errors. */
@Component
public class ReviewRowParser {

    private static final ZoneId ZONE = ZoneId.of("Asia/Almaty");
    private static final Pattern RATING = Pattern.compile("[1-4](\\.\\d)?|5(\\.0)?");
    private static final int MAX_TEXT_LENGTH = 5000;
    private static final int MAX_FIELD_LENGTH = 255;

    public ReviewRow parse(CSVRecord row, String branchCode) throws InvalidRowException {
        List<String> errors = new ArrayList<>();
        if (!row.isConsistent()) {
            throw new InvalidRowException(List.of("the number of values does not match the header"));
        }

        if (!branchCode.equals(get(row, CsvColumn.BRANCH))) {
            errors.add("branch_external_id must be " + branchCode);
        }
        Platform platform = parsePlatform(get(row, CsvColumn.PLATFORM), errors);
        LocalDate date = parseDate(get(row, CsvColumn.DATE), errors);
        BigDecimal rating = parseRating(get(row, CsvColumn.RATING), errors);
        Language language = parseLanguage(get(row, CsvColumn.LANGUAGE), errors);
        String externalId = parseShortField(row, CsvColumn.EXTERNAL_ID, errors);
        String author = parseShortField(row, CsvColumn.AUTHOR, errors);

        String text = get(row, CsvColumn.TEXT);
        if (text == null) {
            text = "";
            if (get(row, CsvColumn.RATING) == null || externalId == null) {
                errors.add("a review without text needs rating and review_external_id");
            }
        } else if (text.length() > MAX_TEXT_LENGTH) {
            errors.add("text is longer than " + MAX_TEXT_LENGTH + " characters");
        }

        if (!errors.isEmpty()) {
            throw new InvalidRowException(errors);
        }
        return new ReviewRow(platform, externalId, date, text, rating, language, author);
    }

    private Platform parsePlatform(String value, List<String> errors) {
        for (Platform platform : Platform.values()) {
            if (platform.getCode().equals(value)) {
                return platform;
            }
        }
        errors.add("source_platform must be one of: "
                + String.join(", ", Arrays.stream(Platform.values()).map(Platform::getCode).toList()));
        return null;
    }

    private Language parseLanguage(String value, List<String> errors) {
        if (value == null) {
            return Language.UNCERTAIN;
        }
        for (Language language : Language.values()) {
            if (language.getCode().equals(value)) {
                return language;
            }
        }
        errors.add("language must be one of: "
                + String.join(", ", Arrays.stream(Language.values()).map(Language::getCode).toList()));
        return null;
    }

    private LocalDate parseDate(String value, List<String> errors) {
        if (value == null) {
            errors.add("review_date is empty");
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.isAfter(LocalDate.now(ZONE))) {
                errors.add("review_date is in the future");
            }
            return date;
        } catch (DateTimeParseException e) {
            errors.add("review_date must look like 2026-10-01");
            return null;
        }
    }

    private BigDecimal parseRating(String value, List<String> errors) {
        if (value == null) {
            return null;
        }
        if (!RATING.matcher(value).matches()) {
            errors.add("rating must be a number from 1 to 5");
            return null;
        }
        return new BigDecimal(value);
    }

    private String parseShortField(CSVRecord row, String column, List<String> errors) {
        String value = get(row, column);
        if (value != null && value.length() > MAX_FIELD_LENGTH) {
            errors.add(column + " is longer than " + MAX_FIELD_LENGTH + " characters");
        }
        return value;
    }

    private String get(CSVRecord row, String column) {
        if (!row.isMapped(column)) {
            return null;
        }
        String value = row.get(column);
        return value.isBlank() ? null : value;
    }
}
