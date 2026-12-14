package sg.isc.registration.common;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CONTENT_TOO_LARGE;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Stable, machine-readable error codes returned as {@code errorCode} in every problem detail. */
@Getter
public enum ErrorCode {

    // 400
    VALIDATION_FAILED(BAD_REQUEST),
    MALFORMED_REQUEST(BAD_REQUEST),

    // 401
    INVALID_CREDENTIALS(UNAUTHORIZED),

    // 404
    RESOURCE_NOT_FOUND(NOT_FOUND),
    COURSE_NOT_FOUND(NOT_FOUND),
    PARTICIPANT_NOT_FOUND(NOT_FOUND),
    REGISTRATION_NOT_FOUND(NOT_FOUND),
    REGISTRATION_NOT_IN_SESSION(NOT_FOUND),
    EXAM_SESSION_NOT_FOUND(NOT_FOUND),
    CERTIFICATE_NOT_FOUND(NOT_FOUND),
    EMAIL_NOT_FOUND(NOT_FOUND),
    PHOTO_NOT_FOUND(NOT_FOUND),

    // 409
    DUPLICATE_OPEN_REGISTRATION(CONFLICT),
    REGISTRATION_STATE_CHANGED(CONFLICT),
    EMAIL_RESEND_IN_PROGRESS(CONFLICT),
    CONCURRENT_MODIFICATION(CONFLICT),
    DUPLICATE_RECORD(CONFLICT),

    // 413
    UPLOAD_TOO_LARGE(CONTENT_TOO_LARGE),

    // 422
    COURSE_INACTIVE(UNPROCESSABLE_CONTENT),
    PARTICIPANT_TOO_YOUNG(UNPROCESSABLE_CONTENT),
    PASSPORT_EXPIRED(UNPROCESSABLE_CONTENT),
    REGISTRATION_NOT_CANCELLABLE(UNPROCESSABLE_CONTENT),
    REGISTRATION_NOT_REREGISTRABLE(UNPROCESSABLE_CONTENT),
    COURSE_MISMATCH(UNPROCESSABLE_CONTENT),
    SESSION_CAPACITY_EXCEEDED(UNPROCESSABLE_CONTENT),
    EXAM_DATE_IN_PAST(UNPROCESSABLE_CONTENT),
    SESSION_ALREADY_RELEASED(UNPROCESSABLE_CONTENT),
    SESSION_EMPTY(UNPROCESSABLE_CONTENT),
    RESULTS_INCOMPLETE(UNPROCESSABLE_CONTENT),
    RELEASE_BEFORE_EXAM_DATE(UNPROCESSABLE_CONTENT),
    PHOTO_INVALID(UNPROCESSABLE_CONTENT),

    // Framework rejections whose status comes from the exception itself (405, 406, 415, ...).
    REQUEST_REJECTED(BAD_REQUEST),

    // 500
    INTERNAL_ERROR(INTERNAL_SERVER_ERROR);

    private final HttpStatus httpStatus;

    ErrorCode(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }
}
