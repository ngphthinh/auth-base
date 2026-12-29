package org.ngphthinh.authbase.exception;

public class TokenExpiredException extends AppException {
    public TokenExpiredException() {
        super(ErrorCode.TOKEN_EXPIRED);
    }
}
