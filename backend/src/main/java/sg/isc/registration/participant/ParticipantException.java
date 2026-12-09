package sg.isc.registration.participant;

import sg.isc.registration.common.ErrorCode;
import sg.isc.registration.common.IscException;

public class ParticipantException extends IscException {

    public ParticipantException(String message, ErrorCode errorCode) {
        super(message, errorCode);
    }
}
