package com.project.lms.shared.service;

import com.project.lms.modules.file.domain.FileManagement;
import com.project.lms.shared.config.ApplicationProperties;
import com.project.lms.shared.config.AwsProperties;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.enums.FileType;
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
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Log4j2
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class S3Service {

    S3Client s3Client;
    S3Presigner s3Presigner;
    AwsProperties awsProperties;
    ApplicationProperties applicationProperties;

    // Image validation constants
    public final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB
    public final String[] ALLOWED_IMAGE_TYPES = {"image/jpeg", "image/jpg", "image/png", "image/gif"};
    
    // Video validation constants
    public final long MAX_VIDEO_SIZE = 500 * 1024 * 1024; // 500MB
    public final String[] ALLOWED_VIDEO_TYPES = {"video/mp4", "video/mpeg", "video/quicktime", "video/x-msvideo", "video/webm"};

    // PDF validation constants
    public final long MAX_PDF_SIZE = 50 * 1024 * 1024; // 50MB
    public final String[] ALLOWED_PDF_TYPES = {"application/pdf"};

    public FileManagement uploadFile(MultipartFile file, Long userId, String folder, FileType fileType) throws AppException {
        try {
            // Validate file based on type
            switch (fileType) {
                case IMAGE -> validateImageFile(file);
                case VIDEO -> validateVideoFile(file);
                case PDF -> validatePdfFile(file);
            }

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
            log.info("Successfully uploaded {} for user {} to S3: {}", fileType.name(), userId, fileUrl);

            return FileManagement.builder()
                    .name(fileName)
                    .url(fileUrl)
                    .size(file.getSize())
                    .contentType(file.getContentType())
                    .path(key)
                    .checksum(DigestUtils.md5DigestAsHex(bytes))
                    .build();

        } catch (IOException e) {
            log.error("Error uploading {} for user {}: {}", fileType.name(), userId, e.getMessage());
            throw new AppException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    public Map<String, String> generatePresignedUrl(String fileName,String contentType, long expirationInMinutes) {
        String key = String.format("%s-%s",UUID.randomUUID(),fileName);

        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(awsProperties.getS3().getBucketName())
                .key(key)
                .contentType(contentType)
                .build();

        PresignedPutObjectRequest presignedRequest = s3Presigner
                .presignPutObject(builder -> builder
                        .signatureDuration(Duration.ofMinutes(expirationInMinutes))
                        .putObjectRequest(objectRequest));

        Map<String,String> result = new HashMap<>();
        result.put("uploadUrl",presignedRequest.url().toString());
        result.put("fileUrl",String.format("https://%s.s3.%s.amazonaws.com/%s", awsProperties.getS3().getBucketName(), awsProperties.getS3().getRegion(), key));
        return result;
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

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("File size cannot exceed " + (MAX_IMAGE_SIZE / (1024 * 1024)) + "MB");
        }

        String contentType = file.getContentType();
        boolean isValidContentType = false;
        for (String allowedType : ALLOWED_IMAGE_TYPES) {
            if (allowedType.equals(contentType)) {
                isValidContentType = true;
                break;
            }
        }

        if (!isValidContentType) {
            throw new IllegalArgumentException("Invalid file type. Only JPEG, JPG, PNG, and GIF are allowed");
        }
    }

    private void validateVideoFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Video file cannot be empty");
        }

        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw new IllegalArgumentException("Video file size cannot exceed " + (MAX_VIDEO_SIZE / (1024 * 1024)) + "MB");
        }

        String contentType = file.getContentType();
        boolean isValidContentType = false;
        for (String allowedType : ALLOWED_VIDEO_TYPES) {
            if (allowedType.equals(contentType)) {
                isValidContentType = true;
                break;
            }
        }

        if (!isValidContentType) {
            throw new IllegalArgumentException("Invalid video file type. Only MP4, MPEG, MOV, AVI, and WEBM are allowed");
        }
    }

    private void validatePdfFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("PDF file cannot be empty");
        }

        if (file.getSize() > MAX_PDF_SIZE) {
            throw new IllegalArgumentException("PDF file size cannot exceed " + (MAX_PDF_SIZE / (1024 * 1024)) + "MB");
        }

        String contentType = file.getContentType();
        boolean isValidContentType = false;
        for (String allowedType : ALLOWED_PDF_TYPES) {
            if (allowedType.equals(contentType)) {
                isValidContentType = true;
                break;
            }
        }

        if (!isValidContentType) {
            throw new IllegalArgumentException("Invalid file type. Only PDF files are allowed");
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
