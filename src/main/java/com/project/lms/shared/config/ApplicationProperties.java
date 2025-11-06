package com.project.lms.shared.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for application-specific settings.
 * Maps to 'app:' properties in application.yml files.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app")
public class ApplicationProperties {
    
    private Frontend frontend = new Frontend();
    private File file = new File();
    private Email email = new Email();
    private Cors cors = new Cors();
    private Redis redis = new Redis();

    @Getter
    @Setter
    public static class Frontend {
        private String baseUrl = "http://localhost:3000";
        private String resetPasswordUrl = "http://localhost:3000/auth/reset-password";
    }

    @Getter
    @Setter
    public static class File {
        private Storage storage = new Storage();

        @Getter
        @Setter
        public static class Storage {
            private String path = "uploads/";
            private String avatarFolder = "avatars/";
            private String thumbnailFolder = "thumbnails/";
            private String materialFolder = "materials/";
            private String videoFolder = "videos/";
            private String maxSize = "10MB";
        }
    }

    @Getter
    @Setter
    public static class Email {
        private String from = "noreply@lms.local";
        private String support = "support@lms.com";
        private String confirmUserEndpoint = "http://localhost:8081/api/auth/verify-email";
        // Front end confirmation endpoint
        private String frontendConfirmEndpoint = "http://localhost:3000/verify";
    }

    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins = "http://localhost:3000,http://localhost:8080";
        private String allowedMethods = "GET,POST,PUT,DELETE,OPTIONS";
        private String allowedHeaders = "Authorization,Content-Type,X-Requested-With";
        private boolean allowCredentials = true;
        private long maxAge = 3600L;
    }

    @Getter
    @Setter
    public static class Redis {
        private String host = "localhost";
        private int port = 6379;
        private String password = "root";
        private int timeout = 2000;
        private Pool pool = new Pool();

        @Getter
        @Setter
        public static class Pool {
            private int maxActive = 8;
            private int maxIdle = 8;
            private int minIdle = 0;
            private long maxWait = -1;
        }
    }
}