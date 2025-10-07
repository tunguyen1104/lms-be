package com.project.lms.shared.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for security-related settings.
 * Maps to 'application.security:' properties in application.yml files.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "application.security")
public class SecurityProperties {
    
    private Jwt jwt = new Jwt();

    @Getter
    @Setter
    public static class Jwt {
        private String secretKey;
        private long accessTokenExpiration = 3600; // 1 hour in seconds  
        private long refreshTokenExpiration = 604800; // 7 days in seconds
        private String issuer = "lms-application";
        private String audience = "lms-users";
        
        // Helper methods for easier usage
        public long getAccessTokenExpirationInMillis() {
            return accessTokenExpiration * 1000;
        }
        
        public long getRefreshTokenExpirationInMillis() {
            return refreshTokenExpiration * 1000;
        }
    }
}