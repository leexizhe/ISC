package sg.isc.registration.registration;

import sg.isc.registration.common.ErrorCode;
import sg.isc.registration.common.IscException;

public class RegistrationException extends IscException {

    public RegistrationException(String message, ErrorCode errorCode) {
        super(message, errorCode);
    }
}
