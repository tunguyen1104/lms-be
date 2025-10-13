package com.project.lms.shared.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "aws")
public class AwsProperties {
    
    private S3 s3 = new S3();

    @Getter
    @Setter
    public static class S3 {
        private String accessKey;
        private String secretKey;
        private String region = "ap-southeast-1";
        private String bucketName;
        private boolean enabled = false;
    }
}
