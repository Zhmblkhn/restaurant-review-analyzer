package kz.reviewlens.service;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

/** Creates CSV files that open correctly in spreadsheets. */
final class CsvWriter {

    private static final String BOM = "\uFEFF";
    private static final String FORMULA_START = "=+-@\t\r";

    private CsvWriter() {
    }

    static byte[] write(List<String> header, List<List<Object>> rows) {
        StringWriter out = new StringWriter().append(BOM);
        try (CSVPrinter printer = new CSVPrinter(out, CSVFormat.RFC4180)) {
            printer.printRecord(header);
            for (List<Object> row : rows) {
                printer.printRecord(row.stream().map(CsvWriter::escapeFormula));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** A spreadsheet would run a text that starts with "=" as a formula. */
    private static Object escapeFormula(Object value) {
        if (value instanceof String text && !text.isEmpty() && FORMULA_START.indexOf(text.charAt(0)) >= 0) {
            return "'" + text;
        }
        return value;
    }
}
