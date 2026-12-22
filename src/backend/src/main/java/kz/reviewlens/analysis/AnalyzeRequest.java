package kz.reviewlens.analysis;

import java.util.List;
import kz.reviewlens.model.Language;

record AnalyzeRequest(String requestedModelVersion, List<Item> reviews) {

    record Item(String id, String text, Language languageHint) {
    }
}
