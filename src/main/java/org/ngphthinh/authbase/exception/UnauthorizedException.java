package org.ngphthinh.authbase.exception;

public class UnauthorizedException extends AppException {
    public UnauthorizedException() {
        super(ErrorCode.UNAUTHORIZED);
    }
}
