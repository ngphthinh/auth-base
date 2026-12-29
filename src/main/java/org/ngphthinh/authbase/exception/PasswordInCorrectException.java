package org.ngphthinh.authbase.exception;

public class PasswordInCorrectException extends AppException {
    public PasswordInCorrectException() {
        super(ErrorCode.PASSWORD_INCORRECT);
    }
}
