package com.project.lms.modules.auth.api;

import com.project.lms.modules.auth.api.dto.*;
import com.project.lms.modules.auth.application.AuthenticationService;
import com.project.lms.shared.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Log4j2
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {

    AuthenticationService authenticationService;

    @PostMapping("/signIn")
    public ResponseEntity<?> login(@Valid @RequestBody SignInRequest request) {
        log.info("Login request received");
        log.debug(request.toString());
        var result = authenticationService.authenticate(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .data(result)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        var result = authenticationService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.builder()
                .data(result)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }

    @PostMapping("/signUp")
    public ResponseEntity<?> register(@Valid @RequestBody UserRegistrationRequest request) {
        var result = authenticationService.register(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .data(result)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }

    @PostMapping("/verify-email")
    public ResponseEntity<?> verifyEmail(@RequestBody String verifyCode) {
        authenticationService.verifyEmail(verifyCode);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(ApiResponse.Status.SUCCESS)
                .message("Email verified successfully! You can now log in.")
                .build());
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        log.info("Forgot password request for email: {}", request.getEmail());
        authenticationService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(ApiResponse.Status.SUCCESS)
                .message("A password reset link has been sent to your email address!")
                .build());
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetTokenRequest secretKey) {
        log.info("Reset password request received");
        authenticationService.resetPassword(secretKey);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(ApiResponse.Status.SUCCESS)
                .message("Token validated successfully")
                .build());
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        log.info("Change password request received");
        authenticationService.changePassword(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(ApiResponse.Status.SUCCESS)
                .message("Password changed successfully")
                .build());
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@Valid @RequestBody LogoutRequest request) {
        log.info("Logout request: {}", request);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .data(authenticationService.logout(request))
                        .status(ApiResponse.Status.SUCCESS)
                        .build()
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        log.info("Refresh token request: {}", request);
        var result = authenticationService.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.builder()
                .data(result)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }
}
