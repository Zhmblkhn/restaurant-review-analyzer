package kz.reviewlens.importer;

import java.util.List;
import kz.reviewlens.model.ImportRowError;

public record ImportResult(int accepted, int duplicates, List<ImportRowError> errors) {
}
