package kz.reviewlens.importer;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import kz.reviewlens.exception.InvalidRequestException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;
import org.springframework.stereotype.Component;

/** Reads the file and checks everything that does not depend on a single row. */
@Component
public class ReviewCsvReader {

    static final int MAX_ROWS = 10_000;

    private static final CSVFormat FORMAT = CSVFormat.RFC4180.builder()
            .setHeader()
            .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW)
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .setTrim(true)
            .get();

    public List<CSVRecord> read(byte[] content) {
        try (CSVParser parser = FORMAT.parse(new StringReader(decode(content)))) {
            checkHeader(parser.getHeaderNames());
            List<CSVRecord> rows = parser.getRecords();
            if (rows.isEmpty()) {
                throw new InvalidRequestException("The file has no reviews");
            }
            if (rows.size() > MAX_ROWS) {
                throw new InvalidRequestException("The file has more than " + MAX_ROWS + " reviews");
            }
            return rows;
        } catch (IOException | UncheckedIOException e) {
            throw new InvalidRequestException("The file is not a valid CSV, check commas and quotes");
        } catch (IllegalArgumentException e) {
            throw new InvalidRequestException("The header has empty or repeated column names");
        }
    }

    private String decode(byte[] content) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(content)).toString();
        } catch (CharacterCodingException e) {
            throw new InvalidRequestException("The file must be saved in UTF-8");
        }
        if (text.indexOf('\0') >= 0) {
            throw new InvalidRequestException("The file is not a text file");
        }
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    private void checkHeader(List<String> header) {
        List<String> missing = CsvColumn.REQUIRED.stream().filter(column -> !header.contains(column)).toList();
        if (!missing.isEmpty()) {
            throw new InvalidRequestException("Missing columns: " + String.join(", ", missing)
                    + ". Columns must be separated by commas");
        }
        List<String> unknown = header.stream().filter(column -> !CsvColumn.ALL.contains(column)).toList();
        if (!unknown.isEmpty()) {
            throw new InvalidRequestException("Unknown columns: " + String.join(", ", unknown));
        }
    }
}
