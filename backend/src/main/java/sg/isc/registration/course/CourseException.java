package sg.isc.registration.course;

import sg.isc.registration.common.ErrorCode;
import sg.isc.registration.common.IscException;

public class CourseException extends IscException {

    public CourseException(String message, ErrorCode errorCode) {
        super(message, errorCode);
    }
}
