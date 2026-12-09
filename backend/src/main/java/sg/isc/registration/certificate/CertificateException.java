package sg.isc.registration.certificate;

import sg.isc.registration.common.ErrorCode;
import sg.isc.registration.common.IscException;

public class CertificateException extends IscException {

    public CertificateException(String message, ErrorCode errorCode) {
        super(message, errorCode);
    }
}
