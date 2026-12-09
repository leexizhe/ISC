package sg.isc.registration.common;

import lombok.Getter;

/** Base of every domain exception; the global handler turns it into a problem detail carrying the error code. */
@Getter
public abstract class IscException extends RuntimeException {

    private final ErrorCode errorCode;

    protected IscException(String message, ErrorCode errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
}
