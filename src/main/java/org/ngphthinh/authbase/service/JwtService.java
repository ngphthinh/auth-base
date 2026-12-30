package org.ngphthinh.authbase.service;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import org.ngphthinh.authbase.dto.response.IntrospectResponse;
import org.ngphthinh.authbase.entity.User;
import org.ngphthinh.authbase.exception.AppException;
import org.ngphthinh.authbase.exception.ErrorCode;
import org.ngphthinh.authbase.exception.GenerateTokenFailedException;
import org.ngphthinh.authbase.exception.IntrospectFailedException;
import org.ngphthinh.authbase.repository.PermissionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JwtService {
    private final ChangePasswordService changePasswordService;
    private final TokenBlackListService tokenBlackListService;
    private final RSAKey rsaKey;
    @Value("${jwt.secret-key}")
    private String SECRET_KEY;

    @Value("${jwt.expiration}")
    private long VALID_DURATION;

    @Value("${spring.application.name}")
    private String ISSUER;

    private static final String SCOPE_CLAIM = "scope";
    private static final String USERNAME_CLAIM = "username";
    private final RefreshTokenService refreshTokenService;
    private final PermissionRepository permissionRepository;


    public String generateAccessToken(User user) {
        JWSHeader jwsHeader = new JWSHeader.Builder(JWSAlgorithm.RS256)
                .type(JOSEObjectType.JWT)
                .keyID(rsaKey.getKeyID())
                .build();

        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .subject(user.getId().toString())
                .claim(USERNAME_CLAIM, user.getEmail())
                .issuer(ISSUER)
                .issueTime(new Date())
                .expirationTime(new Date(Instant.now().plus(VALID_DURATION, ChronoUnit.SECONDS).toEpochMilli()))
                .claim(SCOPE_CLAIM, buildScope(user))
                .jwtID(UUID.randomUUID().toString())
                .build();

        Payload payload = new Payload(claimsSet.toJSONObject());

        JWSObject jwsObject = new JWSObject(jwsHeader, payload);


        try {
            jwsObject.sign(new RSASSASigner(rsaKey));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            throw new GenerateTokenFailedException();
        }
    }

    private String buildScope(User user) {
        if (user.getRole() == null) {
            return "";
        }
        return java.util.stream.Stream.concat(
                        java.util.stream.Stream.of(user.getRole().name()),
                        permissionRepository.findCodesByRoleCode(user.getRole().name()).stream())
                .distinct()
                .collect(Collectors.joining(" "));
    }

    public long getExpiration() {
        return VALID_DURATION;
    }

    /**
     * Generate a refresh token for the given user and save it in Redis.
     * @param user The user for whom the refresh token is being generated.
     * @return The generated refresh token as a String.
     */
    public String generateRefreshToken(User user) {
        String refreshToken = UUID.randomUUID().toString();
        refreshTokenService.saveRefreshToken(refreshToken, user.getId().toString());
        return refreshToken;
    }

    public IntrospectResponse introspect(String token) {

        try {
            SignedJWT signedJWT = verifyToken(token);
            JWTClaimsSet claimsSet = signedJWT.getJWTClaimsSet();
            return IntrospectResponse.builder()
                    .active(true)
                    .scope(claimsSet.getStringClaim(SCOPE_CLAIM))
                    .clientId(claimsSet.getIssuer())
                    .userId(claimsSet.getSubject())
                    .exp(claimsSet.getExpirationTime().getTime() / 1000)
                    .iat(claimsSet.getIssueTime().getTime() / 1000)
                    .sub(claimsSet.getSubject())
                    .build();

        } catch (AppException e) {
            return IntrospectResponse.builder()
                    .active(false)
                    .build();
        } catch (ParseException e) {
            throw new IntrospectFailedException();
        }


    }

    public SignedJWT verifyToken(String token) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(token);
            JWSVerifier verifier = new RSASSAVerifier(rsaKey.toRSAPublicKey());

            boolean verified = signedJWT.verify(verifier);

            Date expirationTime = signedJWT.getJWTClaimsSet().getExpirationTime();
            // Check if the token is valid and not expired
            if (!(verified && expirationTime.after(new Date()))) {
                throw new IntrospectFailedException();
            }
            // Check if blacklisted
            String jitToken = signedJWT.getJWTClaimsSet().getJWTID();
            if (tokenBlackListService.isBlacklisted(jitToken)) {
                throw new AppException(ErrorCode.UNAUTHENTICATED);
            }

            // Check if the token is invalidated due to password change
            Date iatTime = signedJWT.getJWTClaimsSet().getIssueTime();
            String userId = signedJWT.getJWTClaimsSet().getSubject();
            if (changePasswordService.isTokenInvalidationTimestampExists(userId)) {
                long changePasswordDate = Long.parseLong(changePasswordService.getTokenInvalidationTimestamp(userId));
                if (changePasswordDate > iatTime.toInstant().toEpochMilli()) {
                    throw new AppException(ErrorCode.UNAUTHENTICATED);
                }
            }
            return signedJWT;


        } catch (ParseException | JOSEException e) {
            throw new IntrospectFailedException();
        }
    }

    public boolean isTokenValid(String token) {
        try {
            verifyToken(token);
            return true;
        } catch (AppException e) {
            return false;
        }
    }
}


