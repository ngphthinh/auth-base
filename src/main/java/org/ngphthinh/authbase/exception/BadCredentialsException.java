package org.ngphthinh.authbase.exception;

public class BadCredentialsException extends AppException {
    public BadCredentialsException() {
        super(ErrorCode.BAD_CREDENTIALS);
    }
}
