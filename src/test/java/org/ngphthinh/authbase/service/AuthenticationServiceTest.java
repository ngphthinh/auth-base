package org.ngphthinh.authbase.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Date;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.ngphthinh.authbase.dto.response.CurrentUserResponse;
import org.ngphthinh.authbase.dto.request.LoginRequest;
import org.ngphthinh.authbase.dto.request.RefreshTokenRequest;
import org.ngphthinh.authbase.dto.request.ChangePasswordRequest;
import org.ngphthinh.authbase.dto.request.LogoutRequest;
import org.ngphthinh.authbase.dto.request.ForgotPasswordRequest;
import org.ngphthinh.authbase.dto.request.ResetPasswordRequest;
import org.ngphthinh.authbase.enums.RoleName;
import org.ngphthinh.authbase.entity.User;
import org.ngphthinh.authbase.exception.BadCredentialsException;
import org.ngphthinh.authbase.exception.UnauthorizedException;
import org.ngphthinh.authbase.exception.TokenExpiredException;
import org.ngphthinh.authbase.exception.UserNotFoundException;
import org.ngphthinh.authbase.exception.PasswordInCorrectException;
import org.ngphthinh.authbase.exception.PasswordResetTokenInvalidException;
import org.ngphthinh.authbase.mapper.UserMapper;
import org.ngphthinh.authbase.repository.UserRepository;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ngphthinh.authbase.utils.AppUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserMapper userMapper;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private TokenBlackListService tokenBlackListService;

    @Mock
    private AppUtil appUtil;

    @Mock
    private ChangePasswordService changePasswordService;

    @Mock
    private EmailService emailService;

    @Mock
    private PasswordResetService passwordResetService;

    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        authenticationService = new AuthenticationService(userRepository, passwordEncoder, jwtService, userMapper,
                refreshTokenService, tokenBlackListService, appUtil, changePasswordService, emailService,
                passwordResetService);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginReturnsAccessTokenForValidCredentials() {
        LoginRequest request = LoginRequest.builder()
                .email(" USER@example.com ")
                .password("CorrectPassword1!")
                .build();
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("user@example.com")
                .password("encoded-password")
                .role(RoleName.CUSTOMER)
                .build();

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("CorrectPassword1!", "encoded-password")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("signed-access-token");
        when(jwtService.getExpiration()).thenReturn(3600L);

        var response = authenticationService.authenticate(request);

        assertEquals("signed-access-token", response.getAccessToken());
        assertEquals(3600L, response.getExpiresIn());
    }

    @Test
    void loginRejectsWrongPasswordWithBadCredentials() {
        LoginRequest request = LoginRequest.builder()
                .email("user@example.com")
                .password("WrongPassword1!")
                .build();
        User user = User.builder().password("encoded-password").build();
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword1!", "encoded-password")).thenReturn(false);

        BadCredentialsException exception = assertThrows(BadCredentialsException.class,
                () -> authenticationService.authenticate(request));

        assertEquals("BAD_CREDENTIALS", exception.getErrorCode());
        verify(jwtService, never()).generateAccessToken(any(User.class));
    }

    @Test
    void loginRejectsUnknownEmailWithBadCredentials() {
        LoginRequest request = LoginRequest.builder()
                .email("missing@example.com")
                .password("AnyPassword1!")
                .build();
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        BadCredentialsException exception = assertThrows(BadCredentialsException.class,
                () -> authenticationService.authenticate(request));

        assertEquals("BAD_CREDENTIALS", exception.getErrorCode());
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void refreshTokenRotatesTheTokenAndReturnsNewAuthenticationResponse() {
        String oldRefreshToken = "old-refresh-token";
        String newRefreshToken = "new-refresh-token";
        UUID userId = UUID.randomUUID();
        RefreshTokenRequest request = new RefreshTokenRequest(oldRefreshToken);
        User user = User.builder().id(userId).email("user@example.com").fullName("Example User")
                .role(RoleName.CUSTOMER).build();
        CurrentUserResponse currentUser = CurrentUserResponse.builder().id(userId).email(user.getEmail())
                .fullName(user.getFullName()).role(user.getRole()).build();

        when(refreshTokenService.isRefreshTokenExists(oldRefreshToken)).thenReturn(true);
        when(refreshTokenService.getUser(oldRefreshToken)).thenReturn(userId.toString());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(jwtService.generateRefreshToken(user)).thenReturn(newRefreshToken);
        when(jwtService.generateAccessToken(user)).thenReturn("new-access-token");
        when(jwtService.getExpiration()).thenReturn(900L);
        when(userMapper.toCurrentUserResponse(user)).thenReturn(currentUser);

        var response = authenticationService.refreshToken(request);

        assertEquals("new-access-token", response.getAccessToken());
        assertEquals(newRefreshToken, response.getRefreshToken());
        assertEquals(900L, response.getExpiresIn());
        assertEquals(currentUser, response.getUser());
        verify(refreshTokenService).deleteRefreshToken(oldRefreshToken);
    }

    @Test
    void refreshTokenRejectsExpiredToken() {
        RefreshTokenRequest request = new RefreshTokenRequest("expired-refresh-token");
        when(refreshTokenService.isRefreshTokenExists(request.getRefreshToken())).thenReturn(false);

        assertThrows(TokenExpiredException.class, () -> authenticationService.refreshToken(request));
        verify(userRepository, never()).findById(any(UUID.class));
    }

    @Test
    void refreshTokenRejectsMissingUser() {
        String refreshToken = "valid-refresh-token";
        UUID userId = UUID.randomUUID();
        RefreshTokenRequest request = new RefreshTokenRequest(refreshToken);
        when(refreshTokenService.isRefreshTokenExists(refreshToken)).thenReturn(true);
        when(refreshTokenService.getUser(refreshToken)).thenReturn(userId.toString());
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> authenticationService.refreshToken(request));
        verify(refreshTokenService, never()).deleteRefreshToken(refreshToken);
    }

    @Test
    void logoutBlacklistsAccessTokenAndDeletesRefreshToken() throws Exception {
        String accessToken = "access-token";
        String refreshToken = "refresh-token";
        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder()
                        .jwtID("token-id")
                        .expirationTime(new Date(System.currentTimeMillis() + 60_000))
                        .build());
        when(jwtService.verifyToken(accessToken)).thenReturn(signedJWT);

        authenticationService.logout(new LogoutRequest(accessToken, refreshToken));

        verify(tokenBlackListService).blacklistToken(eq("token-id"), anyLong());
        verify(refreshTokenService).deleteRefreshToken(refreshToken);
    }

    @Test
    void changePasswordEncodesNewPasswordAndInvalidatesExistingTokens() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).password("encoded-old-password").build();
        ChangePasswordRequest request = new ChangePasswordRequest("OldPassword1!", "NewPassword1!");
        when(appUtil.userIdFromAuthentication()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.getOldPassword(), user.getPassword())).thenReturn(true);
        when(passwordEncoder.encode(request.getNewPassword())).thenReturn("encoded-new-password");

        authenticationService.changePassword(request);

        assertEquals("encoded-new-password", user.getPassword());
        verify(changePasswordService).saveTokenInvalidationTimestamp(eq(userId.toString()), any());
        verify(refreshTokenService).revokeAllRefreshTokens(userId.toString());
    }

    @Test
    void changePasswordRejectsIncorrectOldPassword() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).password("encoded-old-password").build();
        ChangePasswordRequest request = new ChangePasswordRequest("WrongPassword1!", "NewPassword1!");
        when(appUtil.userIdFromAuthentication()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.getOldPassword(), user.getPassword())).thenReturn(false);

        assertThrows(PasswordInCorrectException.class, () -> authenticationService.changePassword(request));
        verify(passwordEncoder, never()).encode(any());
        verify(refreshTokenService, never()).revokeAllRefreshTokens(any());
    }

    @Test
    void getCurrentUserMapsTheUserForTheTokenSubject() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("user@example.com").fullName("Example User")
                .role(RoleName.CUSTOMER).build();
        CurrentUserResponse expected = CurrentUserResponse.builder().id(userId).email("user@example.com")
                .fullName("Example User").role(RoleName.CUSTOMER).build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userMapper.toCurrentUserResponse(user)).thenReturn(expected);

        setJwtSubject(userId.toString());
        CurrentUserResponse actual = authenticationService.getCurrentUser();

        assertEquals(expected.getId(), actual.getId());
        assertEquals(expected.getEmail(), actual.getEmail());
        assertEquals(expected.getFullName(), actual.getFullName());
        assertEquals(expected.getRole(), actual.getRole());
    }

    @Test
    void getCurrentUserRejectsMalformedSubject() {
        setJwtSubject("not-a-uuid");
        assertThrows(UnauthorizedException.class, () -> authenticationService.getCurrentUser());
        verify(userRepository, never()).findById(any(UUID.class));
    }

    @Test
    void forgotPasswordCreatesResetTokenAndSendsEmailWithoutChangingPassword() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).email("user@example.com").password("existing-hash").build();
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(passwordResetService.createToken(userId.toString())).thenReturn("opaque-reset-token");

        authenticationService.forgotPassword(new ForgotPasswordRequest(" USER@example.com "));

        verify(emailService).sendPasswordResetEmail("user@example.com", "opaque-reset-token");
        assertEquals("existing-hash", user.getPassword());
        verify(refreshTokenService, never()).revokeAllRefreshTokens(any());
    }

    @Test
    void resetPasswordConsumesTokenChangesPasswordAndRevokesSessions() {
        UUID userId = UUID.randomUUID();
        User user = User.builder().id(userId).password("old-hash").build();
        ResetPasswordRequest request = new ResetPasswordRequest("opaque-reset-token", "NewPassword1!");
        when(passwordResetService.consumeToken(request.getToken())).thenReturn(userId.toString());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(request.getNewPassword())).thenReturn("new-hash");

        authenticationService.resetPassword(request);

        assertEquals("new-hash", user.getPassword());
        verify(changePasswordService).saveTokenInvalidationTimestamp(eq(userId.toString()), any());
        verify(refreshTokenService).revokeAllRefreshTokens(userId.toString());
    }

    @Test
    void resetPasswordRejectsUnknownOrExpiredToken() {
        when(passwordResetService.consumeToken("invalid-token")).thenReturn(null);

        assertThrows(PasswordResetTokenInvalidException.class,
                () -> authenticationService.resetPassword(new ResetPasswordRequest("invalid-token", "NewPassword1!")));
        verify(userRepository, never()).findById(any(UUID.class));
    }

    private void setJwtSubject(String subject) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS512")
                .subject(subject)
                .build();
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}



