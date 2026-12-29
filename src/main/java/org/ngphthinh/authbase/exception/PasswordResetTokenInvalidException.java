package org.ngphthinh.authbase.exception;

public class PasswordResetTokenInvalidException extends AppException {
    public PasswordResetTokenInvalidException() {
        super(ErrorCode.PASSWORD_RESET_TOKEN_INVALID);
    }
}
