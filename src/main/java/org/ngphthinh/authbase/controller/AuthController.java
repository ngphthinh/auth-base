package org.ngphthinh.authbase.controller;

import jakarta.validation.Valid;
import org.ngphthinh.authbase.dto.response.ApiResponse;
import org.ngphthinh.authbase.dto.request.RegisterRequest;
import org.ngphthinh.authbase.dto.response.RegisterResponse;
import org.ngphthinh.authbase.enums.ResponseCode;
import org.ngphthinh.authbase.dto.request.LoginRequest;
import org.ngphthinh.authbase.dto.request.RefreshTokenRequest;
import org.ngphthinh.authbase.dto.request.LogoutRequest;
import org.ngphthinh.authbase.dto.request.ChangePasswordRequest;
import org.ngphthinh.authbase.dto.request.ForgotPasswordRequest;
import org.ngphthinh.authbase.dto.request.ResetPasswordRequest;
import org.ngphthinh.authbase.dto.response.AuthenticateResponse;
import org.ngphthinh.authbase.dto.response.CurrentUserResponse;
import org.ngphthinh.authbase.service.AuthenticationService;
import org.ngphthinh.authbase.service.RegistrationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final RegistrationService registrationService;
    private final AuthenticationService authenticationService;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/register")
    public ApiResponse<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.<RegisterResponse>builder()
                .code(ResponseCode.REGISTERED.getCode())
                .message(ResponseCode.REGISTERED.getMessage())
                .data(registrationService.register(request))
                .build();
    }

    @PostMapping("/login")
    public ApiResponse<AuthenticateResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.<AuthenticateResponse>builder()
                .code(ResponseCode.LOGIN_SUCCESS.getCode())
                .message(ResponseCode.LOGIN_SUCCESS.getMessage())
                .data(authenticationService.authenticate(request))
                .build();
    }

    @PostMapping("/refresh-token")
    public ApiResponse<AuthenticateResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.<AuthenticateResponse>builder()
                .code(ResponseCode.TOKEN_REFRESHED.getCode())
                .message(ResponseCode.TOKEN_REFRESHED.getMessage())
                .data(authenticationService.refreshToken(request))
                .build();
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authenticationService.logout(request);
        return ApiResponse.<Void>builder()
                .code(ResponseCode.LOGOUT_SUCCESS.getCode())
                .message(ResponseCode.LOGOUT_SUCCESS.getMessage())
                .data(null)
                .build();
    }

    @PatchMapping("/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authenticationService.changePassword(request);
        return ApiResponse.<Void>builder()
                .code(ResponseCode.PASSWORD_CHANGED.getCode())
                .message(ResponseCode.PASSWORD_CHANGED.getMessage())
                .data(null)
                .build();
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authenticationService.forgotPassword(request);
        return ApiResponse.<Void>builder()
                .code(ResponseCode.PASSWORD_RESET_EMAIL_SENT.getCode())
                .message(ResponseCode.PASSWORD_RESET_EMAIL_SENT.getMessage())
                .data(null)
                .build();
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authenticationService.resetPassword(request);
        return ApiResponse.<Void>builder()
                .code(ResponseCode.PASSWORD_RESET.getCode())
                .message(ResponseCode.PASSWORD_RESET.getMessage())
                .data(null)
                .build();
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> currentUser() {
       return ApiResponse.<CurrentUserResponse>builder()
                .code(ResponseCode.CURRENT_USER_RETRIEVED.getCode())
                .message(ResponseCode.CURRENT_USER_RETRIEVED.getMessage())
                .data(authenticationService.getCurrentUser())
                .build();
    }
}


