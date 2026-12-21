package kz.reviewlens.importer;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import kz.reviewlens.importer.ImportResult.RowError;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.Platform;
import kz.reviewlens.model.Source;
import kz.reviewlens.repository.SourceRepository;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Imports one file. Everything happens in one transaction, so a failure leaves no half-saved data. */
@Service
public class ReviewImporter {

    private final ReviewCsvReader reader;
    private final ReviewRowParser parser;
    private final ReviewWriter writer;
    private final SourceRepository sources;

    public ReviewImporter(
            ReviewCsvReader reader, ReviewRowParser parser, ReviewWriter writer, SourceRepository sources) {
        this.reader = reader;
        this.parser = parser;
        this.writer = writer;
        this.sources = sources;
    }

    @Transactional
    public ImportResult importFile(Branch branch, byte[] content) {
        List<CSVRecord> rows = reader.read(content);
        Map<Platform, Source> sourceCache = new EnumMap<>(Platform.class);
        List<RowError> errors = new ArrayList<>();
        int accepted = 0;
        int duplicates = 0;

        for (CSVRecord record : rows) {
            try {
                ReviewRow row = parser.parse(record, branch.getExternalCode());
                Source source = sourceCache.computeIfAbsent(row.platform(), platform -> getSource(branch, platform));
                if (writer.save(row, source)) {
                    accepted++;
                } else {
                    duplicates++;
                }
            } catch (InvalidRowException e) {
                // the header is row 1
                errors.add(new RowError((int) record.getRecordNumber() + 1, e.getMessage()));
            }
        }
        return new ImportResult(rows.size(), accepted, duplicates, errors.size(), errors);
    }

    private Source getSource(Branch branch, Platform platform) {
        return sources.findByBranchIdAndPlatform(branch.getId(), platform)
                .orElseGet(() -> sources.saveAndFlush(new Source(branch, platform)));
    }
}
