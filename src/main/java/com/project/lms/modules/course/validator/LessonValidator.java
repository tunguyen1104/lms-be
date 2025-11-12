package com.project.lms.modules.course.validator;

import com.project.lms.modules.course.api.dto.LessonRequest;
import com.project.lms.modules.course.domain.LessonRepository;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class LessonValidator {

    private final LessonRepository lessonRepository;

    public void validateTitleUniqueness(Long chapterId, String title, Long excludeLessonId) {
        boolean exists = excludeLessonId != null
                ? lessonRepository.existsByTitleInChapter(chapterId, title, excludeLessonId)
                : lessonRepository.existsByTitleAndChapter_Id(title, chapterId);

        if (exists) {
            throw new AppException(ErrorCode.LESSON_TITLE_EXISTED);
        }
    }

    public void validateLessonForCreation(LessonRequest request, MultipartFile videoFile, Long chapterId) {
        validateTitleUniqueness(chapterId, request.getTitle(), null);
        validateLessonContent(request, videoFile);
    }

    /**
     * Validates lesson content without file upload (for batch creation)
     */
    public void validateLessonContentForCreation(LessonRequest request) {
        if (request.getType() == null) {
            throw new AppException(ErrorCode.LESSON_TYPE_REQUIRED);
        }

        switch (request.getType()) {
            case VIDEO -> {
                // For batch creation, video URL should be provided or will be uploaded later
                if ((request.getVideoUrl() == null || request.getVideoUrl().isBlank())) {
                    throw new AppException(ErrorCode.VIDEO_FILE_REQUIRED);
                }
            }
            case YOUTUBE -> {
                if (request.getVideoUrl() == null || request.getVideoUrl().isBlank()) {
                    throw new AppException(ErrorCode.YOUTUBE_URL_REQUIRED);
                }
                validateYoutubeUrl(request.getVideoUrl());
            }
            case MARKDOWN -> {
                if (request.getContent() == null || request.getContent().isBlank()) {
                    throw new AppException(ErrorCode.CONTENT_REQUIRED);
                }
            }
        }
    }

    /**
     * Validates lesson content with file upload support
     */
    public void validateLessonContent(LessonRequest request, MultipartFile videoFile) {
        if (request.getType() == null) {
            throw new AppException(ErrorCode.LESSON_TYPE_REQUIRED);
        }

        switch (request.getType()) {
            case VIDEO -> {
                if (videoFile == null || videoFile.isEmpty()) {
                    throw new AppException(ErrorCode.VIDEO_FILE_REQUIRED);
                }
                validateVideoFile(videoFile);
            }
            case YOUTUBE -> {
                if (request.getVideoUrl() == null || request.getVideoUrl().isBlank()) {
                    throw new AppException(ErrorCode.YOUTUBE_URL_REQUIRED);
                }
                validateYoutubeUrl(request.getVideoUrl());
            }
            case MARKDOWN -> {
                if (request.getContent() == null || request.getContent().isBlank()) {
                    throw new AppException(ErrorCode.CONTENT_REQUIRED);
                }
            }
        }
    }

    private void validateVideoFile(MultipartFile videoFile) {
        // Check file size (e.g., max 500MB)
        long maxSize = 500 * 1024 * 1024; // 500MB
        if (videoFile.getSize() > maxSize) {
            throw new AppException(ErrorCode.VIDEO_FILE_TOO_LARGE);
        }

        // Check file type
        String contentType = videoFile.getContentType();
        if (contentType == null || !contentType.startsWith("video/")) {
            throw new AppException(ErrorCode.INVALID_VIDEO_FORMAT);
        }
    }

    private void validateYoutubeUrl(String url) {
        // Basic YouTube URL validation
        if (!url.matches("^(https?://)?(www\\.)?(youtube\\.com|youtu\\.be)/.+$")) {
            throw new AppException(ErrorCode.INVALID_YOUTUBE_URL);
        }
    }
}
