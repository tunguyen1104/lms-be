package com.project.lms.modules.course.application;

import com.project.lms.modules.course.api.dto.*;
import com.project.lms.modules.course.domain.*;
import com.project.lms.modules.course.mapper.ChapterMapper;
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

import java.util.List;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Transactional
public class ChapterService {
    
    ChapterRepository chapterRepository;
    CourseRepository courseRepository;
    LessonRepository lessonRepository;
    ChapterMapper chapterMapper;
    LessonMapper lessonMapper;

    public ChapterResponse createChapter(ChapterRequest chapterRequest) {
        log.info("Creating new chapter: {}", chapterRequest.getTitle());

        Course course = courseRepository.findById(chapterRequest.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        if (chapterRepository.existsByTitleAndCourse_Id(chapterRequest.getTitle(), course.getId())) {
            throw new AppException(ErrorCode.CHAPTER_TITLE_EXISTED);
        }

        Integer nextOrder = chapterRepository.findNextOrderIndexChapterByCourseId(course.getId());

        Chapter chapter = chapterMapper.toEntity(chapterRequest);
        chapter.setCourse(course);
        chapter.setOrderIndex(nextOrder);
        Chapter savedChapter = chapterRepository.save(chapter);
        
        log.info("Chapter created successfully with ID: {}", savedChapter.getId());
        return chapterMapper.toChapterResponse(savedChapter);
    }

    @Transactional
    public List<ChapterWithLessonsResponse> createChaptersWithLessons(
            Long courseId,
            List<ChapterWithLessonsRequest> chapterWithLessonRequests
    ) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        List<Chapter> chapters = chapterWithLessonRequests.stream()
                .map(req -> {
                    log.info("Creating chapter with lessons: {}", req.getTitle());

                    Chapter chapter = new Chapter();
                    chapter.setTitle(req.getTitle());
                    chapter.setCourse(course);

                    List<Lesson> lessons = req.getLessons().stream()
                            .map(lessonReq -> {
                                Lesson lesson = lessonMapper.toEntity(lessonReq);
                                lesson.setChapter(chapter);
                                return lesson;
                            })
                            .toList();

                    chapter.setLessons(lessons);
                    return chapter;
                })
                .toList();

        List<Chapter> savedChapters = chapterRepository.saveAll(chapters);

        log.info("{} chapters created successfully for course {}", savedChapters.size(), courseId);

        return savedChapters.stream()
                .map(chapterMapper::toChapterWithLessonsResponse)
                .toList();
    }

    public ChapterResponse updateChapter(Long chapterId, ChapterRequest chapterRequest) {
        log.info("Updating chapter {}: {}", chapterId, chapterRequest.getTitle());
        
        Chapter existingChapter = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        if (!existingChapter.getTitle().equals(chapterRequest.getTitle()) &&
            chapterRepository.existsByTitleAndCourse_Id(chapterRequest.getTitle(), chapterRequest.getCourseId())) {
            throw new AppException(ErrorCode.CHAPTER_TITLE_EXISTED);
        }
        
        existingChapter.setTitle(chapterRequest.getTitle());
        
        Chapter updatedChapter = chapterRepository.save(existingChapter);
        
        log.info("Chapter updated successfully: {}", chapterId);
        return chapterMapper.toChapterResponse(updatedChapter);
    }

    public void deleteChapter(DeleteChapterRequest deleteChapterRequest) {
        log.info("Attempting to delete chapter with ID: {}", deleteChapterRequest.getChapterId());
        
        Chapter chapter = chapterRepository.findById(deleteChapterRequest.getChapterId())
                .orElseThrow(() -> {
                    log.error("Chapter not found with ID: {}", deleteChapterRequest.getChapterId());
                    return new AppException(ErrorCode.CHAPTER_NOT_FOUND);
                });

        // Store chapter info before deletion
        Integer deletedOrderIndex = chapter.getOrderIndex();
        String chapterTitle = chapter.getTitle();
        
        log.info("Deleting chapter '{}' (order: {}) from course ID: {}", chapterTitle, deletedOrderIndex, deleteChapterRequest.getCourseId());
        
        // Check and log lesson count
        long lessonCount = lessonRepository.countByChapterId(deleteChapterRequest.getChapterId());
        if (lessonCount > 0) {
            log.warn("Chapter '{}' contains {} lesson(s) that will be cascade deleted", chapterTitle, lessonCount);
        }

        try {
            // Delete the chapter
            chapterRepository.delete(chapter);
            log.info("Chapter '{}' (ID: {}) and its {} lesson(s) deleted successfully", chapterTitle, deleteChapterRequest.getChapterId(), lessonCount);
            
            // Reorder remaining chapters in the same course
            reorderChaptersAfterDeletion(deleteChapterRequest.getCourseId(), deletedOrderIndex);
            
        } catch (OptimisticLockingFailureException e) {
            log.warn("Concurrency conflict while deleting chapter with ID: {}. It may have been modified or deleted by another user.",
                    deleteChapterRequest.getChapterId(), e);
            throw new AppException(ErrorCode.CONFLICT);
        }
    }

    private void reorderChaptersAfterDeletion(Long courseId, Integer deletedOrderIndex) {
        log.info("Reordering chapters in course {} after deletion at order {}", courseId, deletedOrderIndex);

        var chaptersToReorder = chapterRepository.findByCourseIdAndOrderIndexGreaterThanOrderByOrderIndexAsc(courseId, deletedOrderIndex);
        
        if (!chaptersToReorder.isEmpty()) {
            chaptersToReorder.forEach(ch -> {
                Integer oldOrder = ch.getOrderIndex();
                ch.setOrderIndex(oldOrder - 1);
                log.debug("Chapter '{}' order updated from {} to {}", ch.getTitle(), oldOrder, ch.getOrderIndex());
            });
            
            chapterRepository.saveAll(chaptersToReorder);
            log.info("Successfully reordered {} chapter(s) in course {}", chaptersToReorder.size(), courseId);
        } else {
            log.info("No chapters to reorder in course {}", courseId);
        }
    }
}
