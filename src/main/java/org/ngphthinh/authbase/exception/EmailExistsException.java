package org.ngphthinh.authbase.exception;

public class EmailExistsException extends AppException {
    public EmailExistsException() {
        super(ErrorCode.EMAIL_EXISTS);
    }
}
