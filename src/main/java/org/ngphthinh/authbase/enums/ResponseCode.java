package org.ngphthinh.authbase.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ResponseCode {
    REGISTERED("REGISTERED", "Registration successful", HttpStatus.CREATED),
    LOGIN_SUCCESS("LOGIN_SUCCESS", "Login successful", HttpStatus.OK),
    TOKEN_REFRESHED("TOKEN_REFRESHED", "Token refreshed successfully", HttpStatus.OK),
    LOGOUT_SUCCESS("LOGOUT_SUCCESS", "Logout successful", HttpStatus.OK),
    PASSWORD_CHANGED("PASSWORD_CHANGED", "Password changed successfully", HttpStatus.OK),
    CURRENT_USER_RETRIEVED("CURRENT_USER_RETRIEVED", "Current user retrieved successfully", HttpStatus.OK),
    PASSWORD_RESET_EMAIL_SENT("PASSWORD_RESET_EMAIL_SENT", "If the account exists, a password reset link has been sent", HttpStatus.OK),
    PASSWORD_RESET("PASSWORD_RESET", "Password reset successfully", HttpStatus.OK);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}

