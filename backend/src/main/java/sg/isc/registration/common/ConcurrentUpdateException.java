package sg.isc.registration.common;

/** A conditional UPDATE matched no row because another request changed it first. Retried, then reported as 409. */
public class ConcurrentUpdateException extends RuntimeException {

    public ConcurrentUpdateException(String message) {
        super(message);
    }
}
