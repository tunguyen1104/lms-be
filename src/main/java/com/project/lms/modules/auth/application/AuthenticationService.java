package com.project.lms.modules.auth.application;

import com.project.lms.modules.auth.api.dto.*;
import com.project.lms.modules.auth.domain.InvalidatedToken;
import com.project.lms.modules.auth.domain.InvalidatedTokenRepository;
import com.project.lms.modules.auth.domain.RedisUser;
import com.project.lms.modules.auth.domain.RedisUserRepository;
import com.project.lms.modules.user.api.dto.UserResponse;
import com.project.lms.modules.user.domain.Role;
import com.project.lms.modules.user.domain.RoleRepository;
import com.project.lms.modules.user.domain.UserRepository;
import com.project.lms.shared.config.ApplicationProperties;
import com.project.lms.shared.config.SecurityProperties;
import com.project.lms.shared.enums.TokenType;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.constants.ErrorCode;

import com.project.lms.modules.user.application.UserService;
import com.project.lms.modules.user.domain.User;

import com.project.lms.modules.auth.infrastructure.JwtTokenUtils;

import com.project.lms.shared.service.EmailService;
import io.jsonwebtoken.Claims;
import jakarta.mail.MessagingException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.UnsupportedEncodingException;
import java.util.Date;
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
    RefreshTokenService refreshTokenService;
    UserRepository userRepository;
    RedisUserRepository redisUserRepository;
    EmailService emailService;
    RoleRepository roleRepository;
    ApplicationProperties applicationProperties;
    TemplateEngine templateEngine;
    InvalidatedTokenRepository invalidatedTokenRepository;
    SecurityProperties securityProperties;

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
                .refreshToken(jwtTokenUtils.generateRefreshToken(user))
                .build();

        refreshTokenService.saveRefreshToken(user.getId(),
                token.getRefreshToken(),
                securityProperties.getJwt().getRefreshTokenExpirationInMillis());

        log.info("Event: User login success, email={}, userId={}", request.getEmail(), user.getId());
        log.debug("Exiting authenticate, email={}", request.getEmail());
        return token;
    }

    @Transactional(rollbackFor = Exception.class)
    public RegisterResponse register(UserRegistrationRequest request) {

        if (userRepository.existsByEmail(request.getEmail()) || redisUserRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.USED_EMAIL_USED);
        }

        String verificationToken = UUID.randomUUID().toString();

        RedisUser redisUser = RedisUser.builder()
                .email(request.getEmail())
                .fullName(String.format("%s %s", request.getFirstName(), request.getLastName()))
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .verificationToken(verificationToken)
                .createdAt(java.time.LocalDateTime.now())
                .isGmailAuth(true)
                .build();

        redisUserRepository.save(redisUser);

        try {
            emailService.sendConfirmLink(request.getEmail(), verificationToken);
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Failed to send verification email to {}", request.getEmail(), e);
            throw new AppException(ErrorCode.EMAIL_SEND_FAILED);
        }

        log.info("Event: Gmail user registered temporarily in Redis, email={}", request.getEmail());

        return RegisterResponse.builder()
                .email(request.getEmail())
                .build();
    }

    public void verifyEmail(String verificationCode) {
        verificationCode = verificationCode.replace("\"", "");
        log.debug("Entering verifyEmail, verificationCode={}", verificationCode);
        RedisUser redisUser = redisUserRepository.findByVerificationToken(verificationCode)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // Handle Redis user verification (Gmail users)
        log.debug("Processing Redis user verification, email={}", redisUser.getEmail());

        // Get role for the user
        Role role = roleRepository.findByName(redisUser.getRole())
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

        // Create actual user in database
        User user = User.builder()
                .email(redisUser.getEmail())
                .fullName(redisUser.getFullName())
                .password(redisUser.getPassword())
                .enabled(true)
                .role(role)
                .build();
        userRepository.save(user);

        // Remove from Redis
        redisUserRepository.delete(redisUser);

        log.info("Event: Gmail user email verified and moved to database, email={}, userId={}",
                user.getEmail(), user.getId());
        log.debug("Exiting verifyEmail, userId={}", user.getId());
    }

    public void forgotPassword(ForgotPasswordRequest request) {

        log.debug("Entering forgotPassword, email={}", request.getEmail());

        User user;
        try {
            user = userService.loadUserByUsername(request.getEmail());
        } catch (UsernameNotFoundException exception) {
            log.debug("User not found, email={}", request.getEmail(), exception);
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }

        String resetToken = jwtTokenUtils.generateResetToken(user);

        // Store reset token in Redis with 1 hour expiration
        String resetTokenKey = "reset_token:" + user.getId();
        redisTemplate.opsForValue().set(resetTokenKey, resetToken, 1, TimeUnit.HOURS);

        log.info("Event: Password reset requested, email={}, userId={}", request.getEmail(), user.getId());

        String confirmLink = applicationProperties.getFrontend().getResetPasswordUrl() + "?token=" + resetToken;
        Context context = new Context();
        context.setVariable("confirmLink", confirmLink);
        String emailContent = templateEngine.process("reset-password", context);
        try {
            emailService.sendEmail(user.getEmail(), "Reset Password", emailContent, null);
        } catch (UnsupportedEncodingException | MessagingException e) {
            log.error("Failed to send reset email to {}", user.getEmail(), e);
            throw new AppException(ErrorCode.EMAIL_SEND_FAILED);
        }

        log.info("Event: Reset link has been sent to your email, email={}", user.getEmail());
    }

    public void resetPassword(ResetTokenRequest secretKey) {
        log.debug("Entering resetPassword");

        validateResetToken(secretKey.getSecretKey());
    }

    public User validateResetToken(String resetToken) {
        try {
            String email = jwtTokenUtils.extractEmail(resetToken, TokenType.RESET_TOKEN);

            User user = userService.loadUserByUsername(email);

            if (!user.isEnabled()) {
                log.warn("Inactive user attempted password reset, userId={}", user.getId());
                throw new AppException(ErrorCode.ACCOUNT_DISABLED);
            }

            // Check if reset token exists in Redis
            String resetTokenKey = "reset_token:" + user.getId();
            String storedToken = (String) redisTemplate.opsForValue().get(resetTokenKey);
            if (storedToken == null || !storedToken.equals(resetToken)) {
                log.warn("Reset token not found in Redis or mismatch for userId={}", user.getId());
                throw new AppException(ErrorCode.TOKEN_INVALID);
            }

            return user;
        } catch (UsernameNotFoundException exception) {
            log.debug("User not found during reset token validation", exception);
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }
    }

    public void changePassword(ChangePasswordRequest request) {
        log.debug("Entering changePassword");

        var user = validateResetToken(request.getSecretKey());
        log.debug("Processing password change for userId={}", user.getId());

        // Validate new password confirmation
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            log.warn("Password confirmation mismatch during change, userId={}", user.getId());
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        String resetTokenKey = "reset_token:" + user.getId();
        redisTemplate.delete(resetTokenKey);

        // Update password
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Event: Password changed successfully, userId={}", user.getId());
        log.debug("Exiting changePassword");
    }

    public boolean logout(LogoutRequest request) {
        log.debug("Entering logout, request={}", request);

        // Retrieve authentication
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            log.warn("No authenticated user found for logout attempt");
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        User user = (User) authentication.getPrincipal();
        log.debug("Processing logout for userId={}", user.getId());

        Claims claims = verifyRefreshToken(request.getRefreshToken(), user);

        String jit = claims.getId();
        Date expiryTime = claims.getExpiration();
        invalidatedTokenRepository.save(InvalidatedToken.builder()
                .id(jit)
                .expiryTime(expiryTime)
                .build());

        // Remove refresh token from Redis
        redisTemplate.delete("refresh_token:" + user.getId());
        log.debug("Deleted refresh token from Redis for userId={}", user.getId());

        // Clear authentication context
        SecurityContextHolder.clearContext();
        log.info("Event: User logged out successfully, userId={}", user.getId());
        log.debug("Exiting logout, userId={}", user.getId());
        return true;
    }

    public Claims verifyRefreshToken(String refreshToken, User user) {
        log.debug("Entering verifyRefreshToken, refreshToken={}", refreshToken);

        String userRefreshToken = refreshTokenService.getRefreshToken(user.getId());
        if (userRefreshToken == null) {
            log.warn("No refresh token found in Redis for userId={}", user.getId());
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        if (!userRefreshToken.equals(refreshToken)) {
            log.warn("Invalid refresh token provided for userId={}", user.getId());
            throw new AppException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        Claims claims = jwtTokenUtils.extractAllClaims(refreshToken, TokenType.REFRESH_TOKEN);
        if(!claims.getSubject().equals(user.getEmail()) || claims.getExpiration().before(new Date())) {
            throw new AppException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        if (invalidatedTokenRepository.existsById(claims.getId())) {
            log.warn("Refresh token has been invalidated: {}", claims.getId());
            throw new AppException(ErrorCode.TOKEN_REVOKED);
        }
        return claims;
    }

    public TokenResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        log.debug("Entering refreshToken, refreshToken={}", refreshToken);

        Long userId = jwtTokenUtils.extractUserId(refreshToken,TokenType.REFRESH_TOKEN);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        // Generate new tokens
        String newAccessToken = jwtTokenUtils.generateToken(user);
        String newRefreshToken = jwtTokenUtils.generateRefreshToken(user);

        // Store new refresh token in Redis (replace old one)
        refreshTokenService.saveRefreshToken(userId,
                newRefreshToken,
                securityProperties.getJwt().getRefreshTokenExpirationInMillis());
        log.debug("Stored new refresh token in Redis for userId={}", user.getId());

        // Return new tokens
        TokenResponse response = TokenResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .build();

        log.info("Event: Token refreshed successfully, userId={}", user.getId());
        log.debug("Exiting refreshToken, userId={}", user.getId());
        return response;
    }

    public UserResponse getCurrentUser() {
        return userService.getProfile();
    }

    public void validateAccessToken(String token) {
        String email = jwtTokenUtils.extractEmail(token, TokenType.ACCESS_TOKEN);
        User user = userService.loadUserByUsername(email);
        
        if (!user.isEnabled()) {
            log.warn("❌ Token validation failed: Account disabled, userId={}, email={}", 
                    user.getId(), email);
            throw new AppException(ErrorCode.ACCOUNT_DISABLED);
        }
        
        try {
            if (!jwtTokenUtils.validateToken(token, user, TokenType.ACCESS_TOKEN)) {
                log.warn("❌ Token validation failed: Token does not belong to user, userId={}", 
                        user.getId());
                throw new AppException(ErrorCode.TOKEN_INVALID);
            }
            log.debug("✅ Token validated successfully");
            
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("❌ Error validating token: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
    }
}
