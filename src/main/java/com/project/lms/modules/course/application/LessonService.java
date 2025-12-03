package com.project.lms.modules.course.application;

import com.project.lms.modules.course.api.dto.DeleteLessonRequest;
import com.project.lms.modules.course.api.dto.LessonRequest;
import com.project.lms.modules.course.api.dto.LessonResponse;
import com.project.lms.modules.course.domain.*;
import com.project.lms.modules.course.mapper.LessonMapper;
import com.project.lms.modules.file.api.dto.FileDownloadResponse;
import com.project.lms.modules.file.application.FileService;
import com.project.lms.modules.file.api.dto.FileResponse;
import com.project.lms.modules.file.domain.FileManagement;
import com.project.lms.modules.file.domain.FileRepository;
import com.project.lms.modules.file.mapper.FileMapper;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class LessonService {
    
    LessonRepository lessonRepository;
    ChapterRepository chapterRepository;
    LessonMapper lessonMapper;
    FileService fileService;
    FileRepository fileRepository;
    LessonMaterialRepository lessonMaterialRepository;
    FileMapper fileMapper;

    @Transactional
    public LessonResponse createLesson(Long chapterId, LessonRequest lessonRequest, MultipartFile videoFile, List<MultipartFile> materialFiles) {
        log.info("Creating new lesson: {}", lessonRequest.getTitle());

        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        // Validate content based on lesson type
        validateLessonContent(lessonRequest, videoFile);

        if (lessonRepository.existsByTitleAndChapter_Id(lessonRequest.getTitle(), chapter.getId())) {
            throw new AppException(ErrorCode.LESSON_TITLE_EXISTED);
        }

        Lesson lesson = lessonMapper.toEntity(lessonRequest);
        lesson.setOrderIndex(lessonRepository.getNextOrderIndexLessonByChapter(chapterId));
        lesson.setChapter(chapter);

        // Handle video upload if provided
        if (videoFile != null && !videoFile.isEmpty() && lesson.getType() == Lesson.Type.VIDEO) {
            FileResponse fileResponse = fileService.uploadLessonVideo(videoFile, null);
            lesson.setVideoUrl(fileResponse.getUrl());
            log.info("Video uploaded for new lesson with URL: {}", fileResponse.getUrl());
        }

        Lesson savedLesson = lessonRepository.save(lesson);

        List<FileResponse> uploadedMaterials = processMaterialFiles(materialFiles, savedLesson);

        log.info("Lesson created successfully with ID: {}", savedLesson.getId());
        LessonResponse response = lessonMapper.toResponse(savedLesson);
        response.setMaterials(uploadedMaterials.isEmpty() ? getLessonMaterials(savedLesson.getId()) : uploadedMaterials);
        return response;
    }

    @Transactional
    public LessonResponse updateLesson(Long id, LessonRequest lessonRequest, MultipartFile videoFile, List<MultipartFile> materialFiles) {
        log.info("Updating lesson {}: {}", id, lessonRequest.getTitle());

        Lesson existingLesson = lessonRepository.findByIdWithChapters(id)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        // Validate content based on lesson type
        validateLessonContent(lessonRequest, videoFile);

        if (!existingLesson.getTitle().equals(lessonRequest.getTitle()) &&
                lessonRepository.existsByTitleInChapter(existingLesson.getChapter().getId(), lessonRequest.getTitle(), existingLesson.getId())) {
            throw new AppException(ErrorCode.LESSON_TITLE_EXISTED);
        }

        // Handle video upload if provided
        if (videoFile != null && !videoFile.isEmpty() && lessonRequest.getType() == Lesson.Type.VIDEO) {
            // Delete old video if exists and it's not a YouTube URL
            if (StringUtils.hasText(existingLesson.getVideoUrl()) && !isValidYoutubeUrl(existingLesson.getVideoUrl())) {
                try {
                    fileService.deleteFile(existingLesson.getVideoUrl(), true);
                    log.info("Deleted old video for lesson ID: {}", id);
                } catch (Exception e) {
                    log.warn("Failed to delete old video: {}", e.getMessage());
                }
            }
            
            // Upload new video
            FileResponse fileResponse = fileService.uploadLessonVideo(videoFile, id);
            existingLesson.setVideoUrl(fileResponse.getUrl());
            log.info("Video uploaded for lesson ID: {} with URL: {}", id, fileResponse.getUrl());
        }

        lessonMapper.updateEntityFromRequest(lessonRequest, existingLesson);

        Lesson updatedLesson = lessonRepository.save(existingLesson);

        processMaterialFiles(materialFiles, updatedLesson);

        log.info("Lesson updated successfully: {}", id);
        LessonResponse response = lessonMapper.toResponse(updatedLesson);
        response.setMaterials(getLessonMaterials(updatedLesson.getId()));
        return response;
    }

    private List<FileResponse> processMaterialFiles(List<MultipartFile> materialFiles, Lesson lesson) {
        if (materialFiles == null || materialFiles.isEmpty()) {
            return Collections.emptyList();
        }

        List<FileResponse> uploadedResponses = new ArrayList<>();
        List<LessonMaterial> lessonMaterialsToSave = new ArrayList<>();

        for (MultipartFile file : materialFiles) {
            if (file == null || file.isEmpty()) continue;

            try {
                FileResponse fileResponse = fileService.uploadLessonMaterial(file, lesson.getId());

                FileManagement fileManagement = fileRepository.findByUrl(fileResponse.getUrl())
                        .orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));

                LessonMaterial lessonMaterial = LessonMaterial.builder()
                        .lesson(lesson)
                        .file(fileManagement)
                        .build();

                lessonMaterialsToSave.add(lessonMaterial);
                uploadedResponses.add(fileResponse);

            } catch (Exception e) {
                log.error("Failed to process material file: {}. Skipping...", file.getOriginalFilename(), e);
            }
        }

        if (!lessonMaterialsToSave.isEmpty()) {
            lessonMaterialRepository.saveAll(lessonMaterialsToSave);
            log.info("Saved {} new material links for lesson {}", lessonMaterialsToSave.size(), lesson.getId());
        }

        return uploadedResponses;
    }

    public void validateLessonContent(LessonRequest lessonRequest, MultipartFile videoFile) {
        switch (lessonRequest.getType()) {
            case MARKDOWN -> {
                if (!StringUtils.hasText(lessonRequest.getContent())) {
                    throw new AppException(ErrorCode.LESSON_CONTENT_REQUIRED);
                }
            }
            case VIDEO -> {
                // Video can come from: uploaded file, videoUrl (uploaded URL), or neither (will be added later)
                // No strict validation needed here - it's optional during create/update
            }
            case YOUTUBE -> {
                // YouTube URL must be provided and valid
                if (!StringUtils.hasText(lessonRequest.getVideoUrl()) || !isValidYoutubeUrl(lessonRequest.getVideoUrl())) {
                    throw new AppException(ErrorCode.INVALID_YOUTUBE_URL);
                }
            }
        }
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean isValidYoutubeUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return false;
        }
        // Check for common YouTube URL patterns
        return url.contains("youtube.com/watch?v=") ||
                url.contains("youtu.be/") ||
                url.contains("youtube.com/embed/") ||
                url.contains("youtube.com/v/");
    }

    @Transactional
    public void deleteLesson(DeleteLessonRequest deleteLessonRequest) {
        log.info("Attempting to delete lesson with ID: {}", deleteLessonRequest.getLessonId());
        
        Lesson lesson = lessonRepository.findById(deleteLessonRequest.getLessonId())
                .orElseThrow(() -> {
                    log.error("Lesson not found with ID: {}", deleteLessonRequest.getLessonId());
                    return new AppException(ErrorCode.LESSON_NOT_FOUND);
                });

        // Store lesson info before deletion
        Integer deletedOrderIndex = lesson.getOrderIndex();
        String lessonTitle = lesson.getTitle();
        
        log.info("Deleting lesson '{}' (order: {}) from chapter ID: {}", lessonTitle, deletedOrderIndex, deleteLessonRequest.getChapterId());

        try {
            deleteLessonMaterials(deleteLessonRequest.getLessonId());
            // Delete the lesson
            lessonRepository.delete(lesson);
            log.info("Lesson '{}' (ID: {}) deleted successfully", lessonTitle, deleteLessonRequest.getLessonId());
            
            // Reorder remaining lessons in the same chapter
            reorderLessonsAfterDeletion(deleteLessonRequest.getChapterId(), deletedOrderIndex);

        } catch (OptimisticLockingFailureException e) {
            log.warn("Concurrency conflict while deleting lesson with ID '{}'. "
                            + "It may have been modified by another user.",
                    deleteLessonRequest.getLessonId(), e);
            throw new AppException(ErrorCode.CONFLICT);
        }
    }

    @Transactional
    public void deleteLessonMaterials(Long lessonId) {
        log.info("Deleting all materials for lesson ID: {}", lessonId);
        // Get all materials for this lesson
        List<LessonMaterial> lessonMaterials = lessonMaterialRepository.findByLessonIdWithFile(lessonId);

        if (lessonMaterials.isEmpty()) {
            log.info("No materials found for lesson ID: {}", lessonId);
            return;
        }

        log.info("Found {} material(s) to delete for lesson ID: {}", lessonMaterials.size(), lessonId);

        // Delete each file from storage and database
        for (LessonMaterial lessonMaterial : lessonMaterials) {
            FileManagement file = lessonMaterial.getFile();
            try {
                // Delete file from storage (S3)
                fileService.deleteFile(file.getUrl(), false);
                log.debug("Deleted file from storage: {} (ID: {})", file.getName(), file.getId());
            } catch (Exception e) {
                log.error("Failed to delete file from storage: {} (ID: {}). Error: {}",
                        file.getName(), file.getId(), e.getMessage(), e);
                // Continue deleting other files even if one fails
            }
        }
        // Delete all LessonMaterial entities (triggers cascade for FileManagement)
        lessonMaterialRepository.deleteAll(lessonMaterials);
        log.info("All materials deleted successfully for lesson ID: {}", lessonId);
    }

    private void reorderLessonsAfterDeletion(Long chapterId, Integer deletedOrderIndex) {
        log.info("Reordering lessons in chapter {} after deletion at order {}", chapterId, deletedOrderIndex);

        var lessonsToReorder = lessonRepository.findByChapterIdAndOrderIndexGreaterThanOrderByOrderIndexAsc(chapterId, deletedOrderIndex);
        
        if (!lessonsToReorder.isEmpty()) {
            lessonsToReorder.forEach(lesson -> {
                int oldOrder = lesson.getOrderIndex();
                lesson.setOrderIndex(oldOrder - 1);
                log.debug("Lesson '{}' order updated from {} to {}", lesson.getTitle(), oldOrder, lesson.getOrderIndex());
            });
            
            lessonRepository.saveAll(lessonsToReorder);
            log.info("Successfully reordered {} lesson(s) in chapter {}", lessonsToReorder.size(), chapterId);
        } else {
            log.info("No lessons to reorder in chapter {}", chapterId);
        }
    }

    @Transactional
    public FileResponse uploadLessonMaterial(Long lessonId, MultipartFile file) {
        log.info("Uploading material for lesson ID: {}", lessonId);

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        FileResponse fileResponse = fileService.uploadLessonMaterial(file, lessonId);

        // Link file to lesson through intermediate table
        FileManagement fileManagement = fileRepository.findByUrl(fileResponse.getUrl())
                .orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));
        LessonMaterial lessonMaterial = LessonMaterial.builder()
                .lesson(lesson)
                .file(fileManagement)
                .build();
        
        lessonMaterialRepository.save(lessonMaterial);
        
        log.info("Material uploaded successfully for lesson ID: {} with file URL: {}", lessonId, fileResponse.getUrl());
        return fileResponse;
    }

    @Transactional
    public void deleteLessonVideo(Long lessonId) {
        log.info("Deleting video for lesson ID: {}", lessonId);

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        // Verify lesson type is VIDEO
        if (lesson.getType() != Lesson.Type.VIDEO) {
            throw new AppException(ErrorCode.INVALID_LESSON_CONTENT);
        }

        // Check if video exists
        if (!StringUtils.hasText(lesson.getVideoUrl())) {
            log.warn("No video found for lesson ID: {}", lessonId);
            throw new AppException(ErrorCode.FILE_NOT_FOUND);
        }

        String videoUrl = lesson.getVideoUrl();

        // Only delete from S3 if it's an uploaded video (not YouTube URL)
        if (!isValidYoutubeUrl(videoUrl)) {
            try {
                fileService.deleteFile(videoUrl, true);
                log.info("Deleted uploaded video file from S3 for lesson ID: {}", lessonId);
            } catch (Exception e) {
                log.error("Failed to delete video file from S3: {}", e.getMessage(), e);
                throw new AppException(ErrorCode.FILE_DELETE_FAILED);
            }
        } else {
            log.info("Removed YouTube URL for lesson ID: {}", lessonId);
        }

        // Clear the video URL from lesson
        lesson.setVideoUrl(null);
        lessonRepository.save(lesson);

        log.info("Video deleted successfully for lesson ID: {}", lessonId);
    }

    public LessonResponse getLessonById(Long lessonId) {
        log.info("Fetching lesson details for ID: {}", lessonId);

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        LessonResponse lessonResponse = lessonMapper.toResponse(lesson);
        
        // Fetch and attach materials
        List<FileResponse> materials = getLessonMaterials(lessonId);
        lessonResponse.setMaterials(materials);
        
        log.info("Lesson details fetched successfully for ID: {} with {} material(s)", lessonId, materials.size());
        return lessonResponse;
    }

    public List<FileResponse> getLessonMaterials(Long lessonId) {
        log.info("Fetching materials for lesson ID: {}", lessonId);

        lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        List<LessonMaterial> lessonMaterials = lessonMaterialRepository.findByLessonIdWithFile(lessonId);
        
        log.info("Found {} material(s) for lesson ID: {}", lessonMaterials.size(), lessonId);
        return lessonMaterials.stream()
                .map(lessonMaterial -> {
                    FileManagement file = lessonMaterial.getFile();
                    return fileMapper.toFileResponse(file);
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteLessonMaterial(Long lessonId, String fileId) {
        log.info("Deleting material {} from lesson ID: {}", fileId, lessonId);

        LessonMaterial lessonMaterial = lessonMaterialRepository.findByLessonIdWithFileId(lessonId, fileId)
                .orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));

        FileManagement file = lessonMaterial.getFile();
        try {
            fileService.deleteFile(file.getUrl(), false);
        } catch (Exception e) {
            log.error("Failed to delete file from storage: {} (ID: {}). Error: {}",
                    file.getName(), file.getId(), e.getMessage(), e);
            throw new AppException(ErrorCode.FILE_DELETE_FAILED);
        }

        lessonMaterialRepository.delete(lessonMaterial);
        
        log.info("Material {} deleted successfully from lesson ID: {}", fileId, lessonId);
    }

    public FileDownloadResponse downloadLessonMaterial(Long lessonId, String fileId) {
        log.info("Downloading material {} from lesson ID: {}", fileId, lessonId);

        lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        LessonMaterial lessonMaterial = lessonMaterialRepository.findByLessonIdWithFileId(lessonId, fileId)
                .orElseThrow(() -> new AppException(ErrorCode.FILE_NOT_FOUND));
        
        FileManagement file = lessonMaterial.getFile();
        
        // Download file from storage
        log.info("Downloading file: {} (ID: {}) for lesson ID: {}", file.getName(), file.getId(), lessonId);
        return fileService.downloadFile(file.getUrl());
    }
}
