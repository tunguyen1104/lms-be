package com.project.lms.modules.auth.application;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String PREFIX = "refresh_token:";

    public void saveRefreshToken(Long userId, String token, long expirationMs) {
        redisTemplate.opsForValue().set(
                PREFIX + userId,
                token,
                expirationMs,
                TimeUnit.MILLISECONDS
        );
    }

    public String getRefreshToken(Long userId) {
        return redisTemplate.opsForValue().get(PREFIX + userId);
    }

    public boolean validateRefreshToken(Long userId, String token) {
        String storedToken = redisTemplate.opsForValue().get(PREFIX + userId);
        return token.equals(storedToken);
    }

    public void deleteRefreshToken(Long userId) {
        redisTemplate.delete(PREFIX + userId);
    }
}
