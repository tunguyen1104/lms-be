package com.project.lms.modules.file.api;

import com.project.lms.modules.file.application.FileService;
import com.project.lms.shared.api.ApiResponse;
import com.project.lms.shared.service.S3Service;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/file")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class FileController {

    FileService fileService;
    S3Service s3Service;

    @Operation(summary = "Upload avatar for user", description = "Upload avatar image file to AWS S3 for a specific user")
    @PostMapping("/avatar")
    public ResponseEntity<?> uploadAvatar(@RequestParam("file") MultipartFile file) {
        var fileResponse = fileService.uploadAvatar(file);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(fileResponse)
                        .message("Avatar uploaded successfully")
                        .build()
        );
    }

    @Operation(summary = "Delete user avatar", description = "Delete avatar image from AWS S3 for a specific user")
    @DeleteMapping("/avatar")
    public ResponseEntity<?> deleteAvatar(@NotNull @RequestParam String fileUrl) {

        log.info("Request to delete avatar link: {}", fileUrl);
        fileService.deleteFile(fileUrl);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Avatar deleted successfully")
                        .build()
        );
    }

    @Operation(summary = "Download avatar by URL", description = "Download avatar image from AWS S3 by providing the file URL")
    @GetMapping("/avatar/download")
    public ResponseEntity<byte[]> downloadAvatarByUrl(@RequestParam String fileUrl) {
        log.info("Request to download avatar by URL: {}", fileUrl);

        // Download file from S3
        var fileResponse = fileService.downloadFile(fileUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(fileResponse.getContentType()));
        headers.setContentDispositionFormData("inline", fileResponse.getFileName());
        headers.setContentLength(fileResponse.getContent().length);

        log.info("Successfully downloaded file: {} bytes", fileResponse.getContent().length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(fileResponse.getContent());
    }

    @PostMapping("/presigned-url")
    public ResponseEntity<?> createPresignedUrl(@RequestParam String fileName,
                                                      @RequestParam String contentType) {
        var presignedUrlData = s3Service.generatePresignedUrl(fileName, contentType, 5);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(presignedUrlData)
                        .message("Presigned URL generated successfully")
                        .build()
        );
    }

}
