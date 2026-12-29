package org.ngphthinh.authbase.exception;

public class IntrospectFailedException extends AppException {
    public IntrospectFailedException() {
        super(ErrorCode.INTROSPECT_FAILED);
    }
}
