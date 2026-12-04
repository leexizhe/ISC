package sg.isc.registration.common;

import org.springframework.http.HttpStatus;

/** A rule violation the counter officer can act on. Rendered as a ProblemDetail. */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(String message) {
        this(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    public static BusinessException notFound(String what, Object id) {
        return new BusinessException(HttpStatus.NOT_FOUND, what + " " + id + " not found");
    }

    public HttpStatus getStatus() {
        return status;
    }
}
