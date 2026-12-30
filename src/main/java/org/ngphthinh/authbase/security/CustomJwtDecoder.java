package org.ngphthinh.authbase.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import org.ngphthinh.authbase.dto.request.IntrospectRequest;
import org.ngphthinh.authbase.service.AuthenticationService;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
public class CustomJwtDecoder implements JwtDecoder {
    private final AuthenticationService authenticationService;
    private final NimbusJwtDecoder delegate;

    public CustomJwtDecoder(AuthenticationService authenticationService,
                            RSAKey rsaKey) throws JOSEException {
        this.authenticationService = authenticationService;
        this.delegate = NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        var response = authenticationService.introspect(
                IntrospectRequest.builder().accessToken(token).build());
        if (!response.isActive()) throw new JwtException("Invalid token");
        return delegate.decode(token);
    }
}