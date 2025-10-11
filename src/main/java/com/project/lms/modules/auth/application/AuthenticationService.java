package com.project.lms.modules.auth.application;

import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.constants.ErrorCode;

import com.project.lms.modules.user.application.UserService;
import com.project.lms.modules.user.domain.User;

import com.project.lms.modules.auth.api.dto.SignInRequest;
import com.project.lms.modules.auth.api.dto.TokenResponse;
import com.project.lms.modules.auth.infrastructure.JwtTokenUtils;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
public class AuthenticationService {

    UserService userService;
    PasswordEncoder passwordEncoder;
    JwtTokenUtils jwtTokenUtils;
    RedisTemplate<String, Object> redisTemplate;

    public TokenResponse authenticate(SignInRequest request) {
        log.debug("Entering authenticate, email={}", request.getEmail());
        User user;
        try {
            user = userService.loadUserByUsername(request.getEmail());
        } catch (UsernameNotFoundException exception) {
            log.debug("User not found, email={}", request.getEmail(), exception);
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("Incorrect password attempt, email={}", request.getEmail());
            throw new AppException(ErrorCode.USERNAME_OR_PASSWORD_INCORRECT);
        }

        if (!user.isEnabled()) {
            log.info("Event: Account disabled, email={}, userId={}", request.getEmail(), user.getId());
            throw new AppException(ErrorCode.ACCOUNT_DISABLED);
        }

        var token = TokenResponse.builder()
                .accessToken(jwtTokenUtils.generateToken(user))
                .refreshToken(UUID.randomUUID().toString())
                .build();
        redisTemplate.opsForValue().set(String.valueOf(user.getId()), token.getRefreshToken(), 30, TimeUnit.DAYS);
        log.info("Event: User login success, email={}, userId={}", request.getEmail(), user.getId());
        log.debug("Exiting authenticate, email={}", request.getEmail());
        return token;
    }
}
