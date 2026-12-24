package kz.reviewlens.service;

import java.time.LocalDate;
import kz.reviewlens.exception.InvalidRequestException;

final class Period {

    private Period() {
    }

    static void check(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("from must not be later than to");
        }
    }
}
