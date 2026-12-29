package org.ngphthinh.authbase.exception;

public class InternalServerException extends AppException {
    public InternalServerException() {
        super(ErrorCode.INTERNAL_ERROR);
    }
}
