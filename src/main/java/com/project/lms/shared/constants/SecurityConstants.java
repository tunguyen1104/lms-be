package com.project.lms.shared.constants;

public class SecurityConstants {
    public static final String[] BYPASS_ENDPOINTS = {
            "/api/healthcheck/health",
            "/api/auth/signIn",
            "/api/auth/signUp",
            "/api/auth/refresh",
            "/api/auth/verify-email",
            "/api/auth/reset-password",
            "/api/auth/change-password",
            "/api/auth/forgot-password",

            // Swagger endpoints (OpenAPI 3 with springdoc)
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/swagger-resources/**",
            "/webjars/**"
    };
}
