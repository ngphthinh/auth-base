package org.ngphthinh.authbase.service;

import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import org.ngphthinh.authbase.dto.request.*;
import org.ngphthinh.authbase.dto.response.AuthenticateResponse;
import org.ngphthinh.authbase.dto.response.CurrentUserResponse;
import org.ngphthinh.authbase.dto.response.IntrospectResponse;
import org.ngphthinh.authbase.entity.User;
import org.ngphthinh.authbase.exception.*;
import org.ngphthinh.authbase.mapper.UserMapper;
import org.ngphthinh.authbase.repository.UserRepository;
import org.ngphthinh.authbase.utils.AppUtil;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlackListService tokenBlackListService;
    private final AppUtil appUtil;
    private final ChangePasswordService changePasswordService;
    private final EmailService emailService;
    private final PasswordResetService passwordResetService;

    @Transactional(readOnly = true)
    public AuthenticateResponse authenticate(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(existingUser -> passwordEncoder.matches(request.getPassword(), existingUser.getPassword()))
                .orElseThrow(BadCredentialsException::new);

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        CurrentUserResponse currentUser = userMapper.toCurrentUserResponse(user);

        return AuthenticateResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtService.getExpiration())
                .user(currentUser)
                .build();
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new UnauthorizedException();
        }
        UUID id;
        try {
            id = UUID.fromString(Objects.requireNonNull(jwt.getSubject()));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new UnauthorizedException();
        }

        User user = userRepository.findById(id).orElseThrow(UnauthorizedException::new);
        return userMapper.toCurrentUserResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthenticateResponse refreshToken(RefreshTokenRequest refreshToken) {

        String refreshTokenStr = refreshToken.getRefreshToken();

        if (!refreshTokenService.isRefreshTokenExists(refreshTokenStr)) {
            throw new TokenExpiredException();
        }

        String userId = refreshTokenService.getUser(refreshTokenStr);
        if (userId == null) {
            throw new TokenExpiredException();
        }

        UUID id;
        try {
            id = UUID.fromString(userId);
        } catch (IllegalArgumentException exception) {
            throw new TokenExpiredException();
        }

        User user = userRepository.findById(id)
                .orElseThrow(UserNotFoundException::new);
        String newRefreshToken = jwtService.generateRefreshToken(user);
        refreshTokenService.deleteRefreshToken(refreshTokenStr);

        return buildAuthResponse(user, newRefreshToken);
    }

    private AuthenticateResponse buildAuthResponse(User user, String refreshToken) {
        return AuthenticateResponse.builder()
                .accessToken(jwtService.generateAccessToken(user))
                .refreshToken(refreshToken)
                .expiresIn(jwtService.getExpiration())
                .user(userMapper.toCurrentUserResponse(user))
                .build();
    }
    /**
     * TODO: KHI NÃ€O LÃ€M BAN THÃŒ Má»ž LÃ€M á»ž CHá»– COMMENT
     */
    public IntrospectResponse introspect(IntrospectRequest request) {
        IntrospectResponse introspectResponse = jwtService.introspect(request.getAccessToken());
//        if (introspectResponse.isActive() && introspectResponse.getUserId() != null) {
//            banService.findActiveBanForUser(UUID.fromString(introspectResponse.getUserId()))
//                    .ifPresent(ban -> {
//                        throw new AccountBanException(ban.getEndDate());
//                    });
//        }
        return introspectResponse;
    }

    public void logout(LogoutRequest request) {
        String token = request.getAccessToken();
        String refreshToken = request.getRefreshToken();
        SignedJWT signedJWT = jwtService.verifyToken(token);

        try {
            String jitToken = signedJWT.getJWTClaimsSet().getJWTID();
            long expirationTime = getSecondsUntilExpiration(signedJWT.getJWTClaimsSet().getExpirationTime());

            // store blacklist with time to live equals to the remaining time of the token
            tokenBlackListService.blacklistToken(jitToken, expirationTime);

            refreshTokenService.deleteRefreshToken(refreshToken);
        } catch (ParseException e) {
            throw new UnauthenticatedException();
        }
    }


    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = userRepository.findById(appUtil.userIdFromAuthentication())
                .orElseThrow(UserNotFoundException::new);

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new PasswordInCorrectException();
        }
        // Invalidate all tokens by saving the current timestamp in Redis
        String changedPasswordDate = String.valueOf(Instant.now().toEpochMilli());
        changePasswordService.saveTokenInvalidationTimestamp(user.getId().toString(), changedPasswordDate);

        refreshTokenService.revokeAllRefreshTokens(user.getId().toString());

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
    }

    private long getSecondsUntilExpiration(Date expirationDate) {
        long expirationEpoch = expirationDate.toInstant().getEpochSecond();
        long nowEpoch = Instant.now().getEpochSecond();
        return expirationEpoch - nowEpoch;
    }
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmailIgnoreCase(request.getEmail().trim().toLowerCase(Locale.ROOT))
                .ifPresent(user -> {
                    String resetToken = passwordResetService.createToken(user.getId().toString());
                    emailService.sendPasswordResetEmail(user.getEmail(), resetToken);
                });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String userId = passwordResetService.consumeToken(request.getToken());
        if (userId == null) {
            throw new PasswordResetTokenInvalidException();
        }

        UUID id;
        try {
            id = UUID.fromString(userId);
        } catch (IllegalArgumentException exception) {
            throw new PasswordResetTokenInvalidException();
        }

        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        String invalidationTimestamp = String.valueOf(Instant.now().toEpochMilli());
        changePasswordService.saveTokenInvalidationTimestamp(userId, invalidationTimestamp);
        refreshTokenService.revokeAllRefreshTokens(userId);
    }
}

