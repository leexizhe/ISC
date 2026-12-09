package sg.isc.registration.mail;

import sg.isc.registration.common.ErrorCode;
import sg.isc.registration.common.IscException;

public class EmailException extends IscException {

    public EmailException(String message, ErrorCode errorCode) {
        super(message, errorCode);
    }
}
