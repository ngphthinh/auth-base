package org.ngphthinh.authbase.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    EMAIL_EXISTS("EMAIL_EXISTS", "Email is already registered", HttpStatus.CONFLICT),
    USER_NOT_FOUND("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND),
    BAD_CREDENTIALS("BAD_CREDENTIALS", "Email or password is incorrect", HttpStatus.UNAUTHORIZED),
    PASSWORD_INCORRECT("PASSWORD_INCORRECT", "Current password is incorrect", HttpStatus.BAD_REQUEST),
    TOKEN_EXPIRED("TOKEN_EXPIRED", "Refresh token is expired or invalid", HttpStatus.UNAUTHORIZED),
    PASSWORD_RESET_TOKEN_INVALID("PASSWORD_RESET_TOKEN_INVALID", "Password reset link is expired or invalid", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED("UNAUTHENTICATED", "Authentication is required", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED("UNAUTHORIZED", "Authentication failed or the access token is invalid", HttpStatus.UNAUTHORIZED),
    INVALID_REQUEST("INVALID_REQUEST", "Request validation failed", HttpStatus.BAD_REQUEST),
    BAD_REQUEST("BAD_REQUEST", "Bad request", HttpStatus.BAD_REQUEST),
    VALIDATION_FAILED("VALIDATION_FAILED", "Request validation failed", HttpStatus.BAD_REQUEST),
    INTROSPECT_FAILED("INTROSPECT_FAILED", "Token introspection failed", HttpStatus.INTERNAL_SERVER_ERROR),
    GENERATE_TOKEN_FAILED("GENERATE_TOKEN_FAILED", "Token generation failed", HttpStatus.INTERNAL_SERVER_ERROR),
    INTERNAL_ERROR("INTERNAL_ERROR", "An unexpected error occurred", HttpStatus.INTERNAL_SERVER_ERROR),
    UNCATEGORIZED_EXCEPTION("UNCATEGORIZED_EXCEPTION", "An unexpected error occurred", HttpStatus.INTERNAL_SERVER_ERROR);
    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}







