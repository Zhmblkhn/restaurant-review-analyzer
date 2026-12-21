package kz.reviewlens.exception;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import kz.reviewlens.dto.ApiError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler
    ResponseEntity<ApiError> handle(NotFoundException e) {
        return error(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ApiError> handle(InvalidRequestException e) {
        return error(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ApiError> handle(ConflictException e) {
        return error(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ApiError> handle(BadCredentialsException e) {
        return error(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<ApiError> handle(AuthenticationException e) {
        ApiError body = ApiError.of(HttpStatus.UNAUTHORIZED, "Log in to continue");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer").body(body);
    }

    @ExceptionHandler
    ResponseEntity<ApiError> handle(AccessDeniedException e) {
        return error(HttpStatus.FORBIDDEN, "You have no access to this action or data");
    }

    @ExceptionHandler
    ResponseEntity<ApiError> handle(Exception e) {
        LOG.error("Unexpected error", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong, try again later");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ApiError.Detail> details = e.getFieldErrors().stream()
                .map(this::toDetail)
                .sorted(Comparator.comparing(ApiError.Detail::field))
                .toList();
        ApiError body = ApiError.of(status, "Check the highlighted fields", details);
        return handleExceptionInternal(e, body, headers, status, request);
    }

    /** Spring describes its own errors with ProblemDetail, here they get the common format. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Object error = body instanceof ProblemDetail problem ? ApiError.of(status, problem.getDetail()) : body;
        return new ResponseEntity<>(error, headers, status);
    }

    private ApiError.Detail toDetail(FieldError error) {
        // the API uses snake_case
        String field = error.getField().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        return new ApiError.Detail(field, error.isBindingFailure() ? "has a wrong value" : error.getDefaultMessage());
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(ApiError.of(status, message));
    }
}
