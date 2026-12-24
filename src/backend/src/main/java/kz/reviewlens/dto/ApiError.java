package kz.reviewlens.dto;

import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/** The only error format of the API. Details are filled only for wrong fields. */
public record ApiError(String code, String message, List<Detail> details) {

    public record Detail(String field, String message) {
    }

    public static ApiError of(HttpStatusCode status, String message) {
        return of(status, message, List.of());
    }

    public static ApiError of(HttpStatusCode status, String message, List<Detail> details) {
        String code = HttpStatus.valueOf(status.value()).name().toLowerCase(Locale.ROOT);
        return new ApiError(code, message, details);
    }
}
