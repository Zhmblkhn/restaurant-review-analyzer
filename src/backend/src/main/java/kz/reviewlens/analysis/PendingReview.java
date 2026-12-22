package kz.reviewlens.analysis;

import kz.reviewlens.model.Language;

record PendingReview(Long id, String text, Language language, int attempts) {
}
