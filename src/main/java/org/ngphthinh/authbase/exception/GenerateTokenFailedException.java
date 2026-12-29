package org.ngphthinh.authbase.exception;

public class GenerateTokenFailedException extends AppException {
    public GenerateTokenFailedException() {
        super(ErrorCode.GENERATE_TOKEN_FAILED);
    }
}
