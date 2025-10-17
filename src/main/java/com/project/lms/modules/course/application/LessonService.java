package com.project.lms.modules.course.application;

import com.project.lms.modules.course.api.dto.DeleteLessonRequest;
import com.project.lms.modules.course.api.dto.LessonRequest;
import com.project.lms.modules.course.api.dto.LessonResponse;
import com.project.lms.modules.course.domain.Chapter;
import com.project.lms.modules.course.domain.ChapterRepository;
import com.project.lms.modules.course.domain.Lesson;
import com.project.lms.modules.course.domain.LessonRepository;
import com.project.lms.modules.course.mapper.LessonMapper;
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

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class LessonService {
    
    LessonRepository lessonRepository;
    ChapterRepository chapterRepository;
    LessonMapper lessonMapper;

    @Transactional
    public LessonResponse createLesson(Long chapterId, LessonRequest lessonRequest) {
        log.info("Creating new lesson: {}", lessonRequest.getTitle());
        
        Chapter chapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        if (isInvalidContent(lessonRequest)) {
            throw new AppException(ErrorCode.INVALID_LESSON_CONTENT);
        }

        if (lessonRepository.existsByTitleAndChapterId(lessonRequest.getTitle(), chapter.getId())) {
            throw new AppException(ErrorCode.LESSON_TITLE_EXISTED);
        }

        Lesson lesson = lessonMapper.toEntity(lessonRequest);
        lesson.setOrderIndex(lessonRepository.getNextOrderIndexLessonByChapter(chapterId));
        lesson.setChapter(chapter);

        Lesson savedLesson = lessonRepository.save(lesson);

        log.info("Lesson created successfully with ID: {}", savedLesson.getId());
        return lessonMapper.toResponse(savedLesson);
    }

    @Transactional
    public LessonResponse updateLesson(Long id, LessonRequest lessonRequest) {
        log.info("Updating lesson {}: {}", id, lessonRequest.getTitle());

        Lesson existingLesson = lessonRepository.findByIdWithChapters(id)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        if (isInvalidContent(lessonRequest)) {
            throw new AppException(ErrorCode.INVALID_LESSON_CONTENT);
        }

        if (!existingLesson.getTitle().equals(lessonRequest.getTitle()) &&
                lessonRepository.existsByTitleInChapter(existingLesson.getChapter().getId(), lessonRequest.getTitle(), existingLesson.getId())) {
            throw new AppException(ErrorCode.LESSON_TITLE_EXISTED);
        }

        lessonMapper.updateEntityFromRequest(lessonRequest, existingLesson);

        Lesson updatedLesson = lessonRepository.save(existingLesson);

        log.info("Lesson updated successfully: {}", id);
        return lessonMapper.toResponse(updatedLesson);
    }

    private boolean isInvalidContent(LessonRequest lessonRequest) {
        return switch (lessonRequest.getType()) {
            // StringUtils.hasText() returns false if the string is null or empty.
            case VIDEO -> !StringUtils.hasText(lessonRequest.getVideoUrl());
            case PDF -> !StringUtils.hasText(lessonRequest.getPdfUrl());
            case MARKDOWN -> !StringUtils.hasText(lessonRequest.getContent());
        };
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
            // Delete the lesson
            lessonRepository.delete(lesson);
            log.info("Lesson '{}' (ID: {}) deleted successfully", lessonTitle, deleteLessonRequest.getLessonId());
            
            // Reorder remaining lessons in the same chapter
            reorderLessonsAfterDeletion(deleteLessonRequest.getChapterId(), deletedOrderIndex);
            
        } catch (IllegalArgumentException e) {
            log.error("Invalid lesson ID provided: '{}'. The ID may be null or malformed.",
                    deleteLessonRequest.getLessonId(), e);
            throw new AppException(ErrorCode.INVALID_LESSON_ID);
        } catch (OptimisticLockingFailureException e) {
            log.warn("Concurrency conflict while deleting lesson with ID: '{}'. It may have been modified by another user.",
                    deleteLessonRequest.getLessonId(), e);
            throw new AppException(ErrorCode.CONFLICT);
        }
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
}
