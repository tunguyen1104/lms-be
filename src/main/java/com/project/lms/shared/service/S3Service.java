package com.project.lms.shared.service;

import com.project.lms.modules.file.domain.FileManagement;
import com.project.lms.shared.config.ApplicationProperties;
import com.project.lms.shared.config.AwsProperties;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Service
@Log4j2
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class S3Service {

    S3Client s3Client;
    AwsProperties awsProperties;
    ApplicationProperties applicationProperties;

    public final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    public final String[] ALLOWED_CONTENT_TYPES = {"image/jpeg", "image/jpg", "image/png", "image/gif"};

    public FileManagement uploadFile(MultipartFile file, Long userId, String folder) {
        try {
            // Validate file
            validateFile(file);

            // Generate unique file name
            String fileName = generateFileName(file.getOriginalFilename(), userId);
            String key = applicationProperties.getFile().getStorage().getPath() + folder + fileName;

            byte[] bytes = file.getBytes();

            // Upload file to S3
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(awsProperties.getS3().getBucketName())
                    .key(key)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            // Return the file URL
            String fileUrl = String.format("https://%s.s3.%s.amazonaws.com/%s", awsProperties.getS3().getBucketName(), awsProperties.getS3().getRegion(), key);
            log.info("Successfully uploaded avatar for user {} to S3: {}", userId, fileUrl);

            return FileManagement.builder()
                    .id(UUID.randomUUID().toString())
                    .name(fileName)
                    .url(fileUrl)
                    .size(file.getSize())
                    .contentType(file.getContentType())
                    .path(key)
                    .checksum(DigestUtils.md5DigestAsHex(bytes))
                    .build();

        } catch (IOException e) {
            log.error("Error uploading avatar for user {}: {}", userId, e.getMessage());
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    public void deleteFile(String fileUrl) {
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(awsProperties.getS3().getBucketName())
                    .key(fileUrl)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("Successfully deleted file from S3: {}", fileUrl);

        } catch (Exception e) {
            log.error("Error deleting file from S3: {}", e.getMessage());
            throw new AppException(ErrorCode.FILE_DELETE_FAILED);
        }
    }

    private String generateFileName(String originalFileName, Long userId) {
        String extension = "";
        if (originalFileName != null && originalFileName.lastIndexOf('.') > 0) {
            extension = originalFileName.substring(originalFileName.lastIndexOf('.'));
        }
        return String.format("user_%d_%s%s", userId, UUID.randomUUID(), extension);
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size cannot exceed " + (MAX_FILE_SIZE / (1024 * 1024)) + "MB");
        }

        String contentType = file.getContentType();
        boolean isValidContentType = false;
        for (String allowedType : ALLOWED_CONTENT_TYPES) {
            if (allowedType.equals(contentType)) {
                isValidContentType = true;
                break;
            }
        }

        if (!isValidContentType) {
            throw new IllegalArgumentException("Invalid file type. Only JPEG, JPG, PNG, and GIF are allowed");
        }
    }

    public byte[] downloadFile(String fileUrl) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(awsProperties.getS3().getBucketName())
                    .key(fileUrl)
                    .build();

            // Download the file content as bytes
            byte[] fileContent = s3Client.getObject(getObjectRequest).readAllBytes();
            log.info("Successfully downloaded file from S3: {}", fileUrl);

            return fileContent;

        } catch (Exception e) {
            log.error("Error downloading file from S3 URL {}: {}", fileUrl, e.getMessage());
            throw new AppException(ErrorCode.FILE_DOWNLOAD_FAILED);
        }
    }
}
