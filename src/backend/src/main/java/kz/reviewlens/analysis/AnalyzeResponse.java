package kz.reviewlens.analysis;

import java.math.BigDecimal;
import java.util.List;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Polarity;

record AnalyzeResponse(String modelVersion, List<Result> results) {

    record Result(String id, Language language, Polarity overallPolarity, List<Aspect> aspects) {
    }

    record Aspect(AspectCode code, Polarity polarity, BigDecimal confidence) {
    }
}
