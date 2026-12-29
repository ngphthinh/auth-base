package org.ngphthinh.authbase.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.ngphthinh.authbase.dto.request.ChangePasswordRequest;
import org.ngphthinh.authbase.dto.request.ForgotPasswordRequest;
import org.ngphthinh.authbase.dto.request.LoginRequest;
import org.ngphthinh.authbase.dto.request.LogoutRequest;
import org.ngphthinh.authbase.dto.request.RefreshTokenRequest;
import org.ngphthinh.authbase.dto.request.RegisterRequest;
import org.ngphthinh.authbase.dto.request.ResetPasswordRequest;
import org.ngphthinh.authbase.dto.response.AuthenticateResponse;
import org.ngphthinh.authbase.dto.response.CurrentUserResponse;
import org.ngphthinh.authbase.dto.response.RegisterResponse;
import org.ngphthinh.authbase.enums.RoleName;
import org.ngphthinh.authbase.service.AuthenticationService;
import org.ngphthinh.authbase.service.RegistrationService;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {
    @Mock
    private RegistrationService registrationService;

    @Mock
    private AuthenticationService authenticationService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(registrationService, authenticationService))
                .setValidator(validator)
                .build();
    }

    @Test
    void registerReturnsCreatedAndRegistrationResponse() throws Exception {
        RegisterResponse response = RegisterResponse.builder()
                .id(UUID.randomUUID()).email("user@example.com").role(RoleName.CUSTOMER).build();
        when(registrationService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(
                                "user@example.com", "StrongPass1!", "Example User"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("REGISTERED"))
                .andExpect(jsonPath("$.data.email").value("user@example.com"));

        verify(registrationService).register(any(RegisterRequest.class));
    }

    @Test
    void registerRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(
                                "invalid-email", "weak", "Example User"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginReturnsAuthenticationResponse() throws Exception {
        when(authenticationService.authenticate(any(LoginRequest.class))).thenReturn(
                AuthenticateResponse.builder().accessToken("access-token").refreshToken("refresh-token")
                        .expiresIn(900L).build());

        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("user@example.com", "Pass1!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("LOGIN_SUCCESS"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"));
    }

    @Test
    void refreshTokenReturnsNewAuthenticationResponse() throws Exception {
        when(authenticationService.refreshToken(any(RefreshTokenRequest.class))).thenReturn(
                AuthenticateResponse.builder().accessToken("new-access-token").expiresIn(900L).build());

        mockMvc.perform(post("/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest("refresh-token"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TOKEN_REFRESHED"))
                .andExpect(jsonPath("$.data.accessToken").value("new-access-token"));
    }

    @Test
    void logoutReturnsSuccess() throws Exception {
        mockMvc.perform(post("/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LogoutRequest("access-token", "refresh-token"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("LOGOUT_SUCCESS"));

        verify(authenticationService).logout(any(LogoutRequest.class));
    }

    @Test
    void changePasswordReturnsSuccess() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest("OldPass1!", "NewPass1!");

        mockMvc.perform(patch("/v1/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGED"));

        verify(authenticationService).changePassword(any(ChangePasswordRequest.class));
    }

    @Test
    void currentUserReturnsCurrentUserResponse() throws Exception {
        CurrentUserResponse user = CurrentUserResponse.builder().id(UUID.randomUUID())
                .email("user@example.com").fullName("Example User").role(RoleName.CUSTOMER).build();
        when(authenticationService.getCurrentUser()).thenReturn(user);

        mockMvc.perform(get("/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("CURRENT_USER_RETRIEVED"))
                .andExpect(jsonPath("$.data.email").value("user@example.com"));
    }

    @Test
    void forgotPasswordReturnsGenericSuccessResponse() throws Exception {
        mockMvc.perform(post("/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("user@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PASSWORD_RESET_EMAIL_SENT"));

        verify(authenticationService).forgotPassword(any(ForgotPasswordRequest.class));
    }

    @Test
    void resetPasswordAcceptsResetTokenAndNewPassword() throws Exception {
        ResetPasswordRequest request = new ResetPasswordRequest("opaque-reset-token", "NewPassword1!");

        mockMvc.perform(post("/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("PASSWORD_RESET"));

        verify(authenticationService).resetPassword(any(ResetPasswordRequest.class));
    }
}
