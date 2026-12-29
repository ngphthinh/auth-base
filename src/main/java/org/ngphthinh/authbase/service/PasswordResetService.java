package org.ngphthinh.authbase.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Service
public class PasswordResetService {
    private static final String TOKEN_PREFIX = "password-reset:";
    private final RedisTemplate<String, String> redis;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${jwt.password-reset-duration:900}")
    private long tokenDurationSeconds;

    public PasswordResetService(@Qualifier("redisTemplate") RedisTemplate<String, String> redis) {
        this.redis = redis;
    }

    public String createToken(String userId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redis.opsForValue().set(TOKEN_PREFIX + token, userId, tokenDurationSeconds, TimeUnit.SECONDS);
        return token;
    }

    public String consumeToken(String token) {
        return redis.opsForValue().getAndDelete(TOKEN_PREFIX + token);
    }
}
