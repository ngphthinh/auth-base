package org.ngphthinh.authbase.exception;

public class InvalidRequestException extends AppException {
    public InvalidRequestException() {
        super(ErrorCode.INVALID_REQUEST);
    }
}
