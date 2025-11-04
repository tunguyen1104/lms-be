package com.project.lms.infrastructure.config;

import com.project.lms.shared.config.AwsProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@Log4j2
@RequiredArgsConstructor
public class S3Config {

    private final AwsProperties awsProperties;

    @Bean
    public S3Client s3Client() {
        try {
            AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(awsProperties.getS3().getAccessKey(), awsProperties.getS3().getSecretKey());
            
            return S3Client.builder()
                    .region(Region.of(awsProperties.getS3().getRegion()))
                    .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
                    .build();
        } catch (Exception e) {
            log.error("Error creating S3 client: {}", e.getMessage());
            throw new RuntimeException("Failed to create S3 client", e);
        }
    }

    @Bean
    public S3Presigner s3Presigner() {
        try {
            AwsBasicCredentials awsCredentials = AwsBasicCredentials.create(awsProperties.getS3().getAccessKey(), awsProperties.getS3().getSecretKey());

            return S3Presigner.builder()
                    .region(Region.of(awsProperties.getS3().getRegion()))
                    .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
                    .build();
        } catch (Exception e) {
            log.error("Error creating S3 presigner: {}", e.getMessage());
            throw new RuntimeException("Failed to create S3 presigner", e);
        }
    }
}