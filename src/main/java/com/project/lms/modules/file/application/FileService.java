package com.project.lms.modules.file.application;

import com.project.lms.modules.file.api.dto.FileDownloadResponse;
import com.project.lms.modules.file.api.dto.FileResponse;
import com.project.lms.modules.file.domain.FileManagement;
import com.project.lms.modules.file.domain.FileRepository;
import com.project.lms.modules.file.mapper.FileMapper;
import com.project.lms.modules.user.application.UserService;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRole;
import com.project.lms.shared.config.ApplicationProperties;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.enums.FileType;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.service.S3Service;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
public class FileService {
    S3Service s3Service;
    FileRepository fileRepository;
    FileMapper fileMapper;
    ApplicationProperties applicationProperties;
    UserService userService;
    AuthenticationFacade authenticationFacade;

    public FileResponse uploadAvatar(MultipartFile uploadFile) {
        User user = authenticationFacade.getAuthenticatedUser();
        log.info("Request to upload avatar for user ID: {}", user.getId());

        // Delete old avatar if exists
        if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
            try {
                log.info("Deleting old avatar for user ID: {}", user.getId());
                this.deleteFile(user.getAvatarUrl(), true);
            } catch (AppException e) {
                log.warn("Failed to delete old avatar, continuing with upload: {}", e.getMessage());
            }
        }

        FileResponse file = this.uploadFile(uploadFile, user, applicationProperties.getFile().getStorage().getAvatarFolder(), FileType.IMAGE);

        // Delete old avatar if exists
        if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
            try {
                log.info("Deleting old avatar for user ID: {}", user.getId());
                this.deleteFile(user.getAvatarUrl(), true);
            } catch (AppException e) {
                log.warn("Failed to delete old avatar, continuing with upload: {}", e.getMessage());
            }
        }

        // Update user's avatar URL in database
        userService.updateUserAvatar(user.getId(), file.getUrl());

        return file;
    }

    public String uploadThumbnailCourse(MultipartFile uploadFile) {
        User user = authenticationFacade.getAuthenticatedUser();
        log.info("Request to upload thumbnail for user ID: {}", user.getId());

        FileResponse file = this.uploadFile(uploadFile, user, applicationProperties.getFile().getStorage().getThumbnailFolder(), FileType.IMAGE);
        return file.getUrl();
    }

    public FileResponse uploadLessonVideo(MultipartFile uploadFile, Long lessonId) {
        User user = authenticationFacade.getAuthenticatedUser();
        log.info("Request to upload lesson video for lesson ID: {} by user ID: {}", lessonId, user.getId());

        return this.uploadFile(uploadFile, user, applicationProperties.getFile().getStorage().getVideoFolder(), FileType.VIDEO);
    }

    public FileResponse uploadLessonMaterial(MultipartFile uploadFile, Long lessonId) {
        User user = authenticationFacade.getAuthenticatedUser();
        log.info("Request to upload lesson PDF for lesson ID: {} by user ID: {}", lessonId, user.getId());

        return this.uploadFile(uploadFile, user, applicationProperties.getFile().getStorage().getMaterialFolder(), FileType.PDF);
    }

    public FileResponse uploadFile(MultipartFile uploadedFile, User user, String folder, FileType fileType) {
        FileManagement fileManagement = s3Service.uploadFile(uploadedFile, user.getId(), folder, fileType);
        fileManagement.setUploadedBy(user);
        fileRepository.save(fileManagement);
        return fileMapper.toFileResponse(fileManagement);
    }

    public FileDownloadResponse downloadFile(String fileUrl) {
        FileManagement fileManagement = fileRepository.findByUrl(fileUrl).orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));
        byte[] fileContent = s3Service.downloadFile(fileManagement.getPath());
        return new FileDownloadResponse(fileContent, fileManagement.getName(), fileManagement.getContentType());
    }

    public void deleteFile(String fileUrl, boolean deleteFileManagement) {
        FileManagement fileManagement = fileRepository.findByUrl(fileUrl).orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));
        this.checkPermission(fileManagement);

        String avatarFolder = applicationProperties.getFile().getStorage().getAvatarFolder();
        if (fileManagement.getPath().contains(avatarFolder)) {
            userService.clearUserAvatar(fileManagement.getUploadedBy().getId());
        }

        s3Service.deleteFile(fileManagement.getPath());

        String avatarFolder = applicationProperties.getFile().getStorage().getAvatarFolder();
        String filePath = fileManagement.getPath();
        if (filePath != null && filePath.contains(avatarFolder)) {
            userService.clearUserAvatar(fileManagement.getUploadedBy().getId());
        }

        if (deleteFileManagement) {
            fileRepository.delete(fileManagement);
        }
    }

    public void checkPermission(FileManagement fileManagement) {
        User user = authenticationFacade.getAuthenticatedUser();
        boolean isAdmin = user.getRole().getName().equals(UserRole.ADMIN.name());

        // Allow admin to delete any file, others can only delete their own files
        if (!isAdmin && !fileManagement.getUploadedBy().getEmail().equals(user.getEmail())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    public void deleteFile(String fileUrl) {
        this.deleteFile(fileUrl, true);
    }

    private Long extractUserIdFromFileName(String fileName) {
        if (fileName == null || !fileName.startsWith("user_")) {
            throw new AppException(ErrorCode.FILE_NAME_INVALID);
        }

        try {
            String[] parts = fileName.split("_", 3);
            if (parts.length < 3) {
                return null;
            }
            return Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            throw new AppException(ErrorCode.FILE_NAME_INVALID);
        }
    }

}
