package sg.isc.registration.session;

import sg.isc.registration.common.ErrorCode;
import sg.isc.registration.common.IscException;

public class ExamSessionException extends IscException {

    public ExamSessionException(String message, ErrorCode errorCode) {
        super(message, errorCode);
    }
}
