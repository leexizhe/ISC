package sg.isc.registration.common;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CONTENT_TOO_LARGE;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static sg.isc.registration.common.ErrorCode.CONCURRENT_MODIFICATION;
import static sg.isc.registration.common.ErrorCode.DUPLICATE_RECORD;
import static sg.isc.registration.common.ErrorCode.INTERNAL_ERROR;
import static sg.isc.registration.common.ErrorCode.INVALID_CREDENTIALS;
import static sg.isc.registration.common.ErrorCode.MALFORMED_REQUEST;
import static sg.isc.registration.common.ErrorCode.REQUEST_REJECTED;
import static sg.isc.registration.common.ErrorCode.RESOURCE_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.UPLOAD_TOO_LARGE;
import static sg.isc.registration.common.ErrorCode.VALIDATION_FAILED;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.servlet.autoconfigure.MultipartProperties;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** The only place exceptions are caught; every error leaves as an RFC 9457 problem detail with an errorCode. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String ERROR_CODE = "errorCode";
    private static final String FIELD_ERRORS = "fieldErrors";
    private static final String GENERIC_FAILURE = "Something went wrong. Please try again or contact support.";
    private static final String UPLOAD_TOO_LARGE_DETAIL = "The file is too large. The limit is %d MB.";

    private final String uploadTooLargeDetail;

    // Built from spring.servlet.multipart.max-file-size, so the message always states the configured limit.
    public GlobalExceptionHandler(MultipartProperties multipartProperties) {
        this.uploadTooLargeDetail = UPLOAD_TOO_LARGE_DETAIL.formatted(
                multipartProperties.getMaxFileSize().toMegabytes());
    }

    @ExceptionHandler(IscException.class)
    ProblemDetail handleDomain(IscException ex) {
        return buildProblemDetail(ex.getErrorCode().getHttpStatus(), ex.getErrorCode(), ex, ex.getMessage());
    }

    // MethodArgumentNotValidException (request bodies) and BindException (query records) share this shape.
    @ExceptionHandler(BindException.class)
    ProblemDetail handleValidation(BindException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getFieldErrors().forEach(fe -> fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        ProblemDetail problem =
                buildProblemDetail(BAD_REQUEST, VALIDATION_FAILED, ex, "Please correct the highlighted fields");
        problem.setProperty(FIELD_ERRORS, fieldErrors);
        return problem;
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ProblemDetail handleParameterValidation(HandlerMethodValidationException ex) {
        return buildProblemDetail(BAD_REQUEST, VALIDATION_FAILED, ex, "One or more request parameters are invalid");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail handleMalformed(Exception ex) {
        return buildProblemDetail(BAD_REQUEST, MALFORMED_REQUEST, ex, "The request could not be read");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail handleUploadTooLarge(MaxUploadSizeExceededException ex) {
        return buildProblemDetail(CONTENT_TOO_LARGE, UPLOAD_TOO_LARGE, ex, uploadTooLargeDetail);
    }

    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail handleAuthentication(AuthenticationException ex) {
        return buildProblemDetail(UNAUTHORIZED, INVALID_CREDENTIALS, ex, "Invalid username or password");
    }

    @ExceptionHandler({ConcurrentUpdateException.class, ObjectOptimisticLockingFailureException.class})
    ProblemDetail handleConcurrentUpdate(Exception ex) {
        return buildProblemDetail(
                CONFLICT,
                CONCURRENT_MODIFICATION,
                ex,
                "This record was changed by another action. Please refresh and try again.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegrity(DataIntegrityViolationException ex) {
        return buildProblemDetail(
                CONFLICT, DUPLICATE_RECORD, ex, "The record conflicts with existing data (duplicate or still in use).");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        // Spring MVC's own rejections (unknown route, wrong method, missing parameter) keep their status.
        if (ex instanceof ErrorResponse rejection) {
            HttpStatus status = HttpStatus.valueOf(rejection.getStatusCode().value());
            ErrorCode errorCode = status == NOT_FOUND ? RESOURCE_NOT_FOUND : REQUEST_REJECTED;
            return buildProblemDetail(status, errorCode, ex, status.getReasonPhrase());
        }
        return buildProblemDetail(INTERNAL_SERVER_ERROR, INTERNAL_ERROR, ex, GENERIC_FAILURE);
    }

    private ProblemDetail buildProblemDetail(HttpStatus status, ErrorCode errorCode, Exception ex, String detail) {
        if (status.is5xxServerError()) {
            log.error("Request failed status={} errorCode={}", status.value(), errorCode, ex);
        } else {
            log.warn("Request rejected status={} errorCode={} detail={}", status.value(), errorCode, ex.getMessage());
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty(ERROR_CODE, errorCode.name());
        return problem;
    }
}
