package com.project.lms.modules.course.application;

import com.project.lms.modules.course.validator.LessonValidator;
import com.project.lms.modules.course.api.dto.*;
import com.project.lms.modules.course.domain.*;
import com.project.lms.modules.course.mapper.ChapterMapper;
import com.project.lms.modules.course.mapper.LessonMapper;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.exceptions.BatchValidationException;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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
    LessonService lessonService;
    LessonValidator lessonValidator;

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
    public BatchChapterCreationResponse createChaptersWithLessons(
            Long courseId,
            List<ChapterWithLessonsRequest> chapterWithLessonRequests
    ) {
        log.info("Creating {} chapters with lessons for course {}",
                chapterWithLessonRequests.size(), courseId);

        Course course = courseRepository.findByIdWithChapters(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Pre-validate everything
        ValidationResult validationResult = validateAllChaptersWithLessons(
                course,
                chapterWithLessonRequests
        );

        if (validationResult.hasErrors()) {
            log.error("Validation failed for batch chapter creation: {}",
                    validationResult.getErrors());
            throw new BatchValidationException(validationResult);
        }

        int nextChapterOrder = chapterRepository.getNextOrderIndexByChapter(courseId);

        // Create all chapters with lessons
        List<Chapter> newChapters = IntStream.range(0, chapterWithLessonRequests.size())
                .mapToObj(i -> createChapterWithLessons(
                        chapterWithLessonRequests.get(i),
                        course,
                        nextChapterOrder + i
                ))
                .toList();

        // Add chapters to course using helper method
        newChapters.forEach(course::addChapter);

        // Save through course to leverage cascading
        Course savedCourse = courseRepository.save(course);

        // Extract saved chapters (last N chapters)
        List<Chapter> savedChapters = savedCourse.getChapters()
                .subList(
                        savedCourse.getChapters().size() - newChapters.size(),
                        savedCourse.getChapters().size()
                );

        int totalLessons = savedChapters.stream()
                .mapToInt(c -> c.getLessons().size())
                .sum();

        log.info("{} chapters with {} total lessons created for course {}",
                savedChapters.size(), totalLessons, courseId);

        return BatchChapterCreationResponse.builder()
                .chapters(savedChapters.stream()
                        .map(chapterMapper::toChapterWithLessonsResponse)
                        .toList())
                .totalChapters(savedChapters.size())
                .totalLessons(totalLessons)
                .build();
    }

    @Transactional
    public ChapterWithLessonsResponse updateChapterWithLessons(Long chapterId, ChapterWithLessonsRequest request) {
        log.info("Updating chapter with ID: {}", chapterId);

        // Use fetch join to avoid N+1
        Chapter chapter = chapterRepository.findByIdWithLessons(chapterId)
                .orElseThrow(() -> new AppException(ErrorCode.CHAPTER_NOT_FOUND));

        // Convert existing lessons into a map for fast lookup
        Map<Long, Lesson> existingLessons = chapter.getLessons()
                .stream()
                .collect(Collectors.toMap(Lesson::getId, Function.identity()));

        Set<Long> processedLessonIds = new HashSet<>();
        List<Lesson> newLessons = new ArrayList<>();

        // Process each lesson in request
        for (LessonRequest lessonReq : request.getLessons()) {
            if (lessonReq.getId() != null && existingLessons.containsKey(lessonReq.getId())) {
                // Update existing lesson
                Lesson existingLesson = existingLessons.get(lessonReq.getId());
                updateExistingLesson(existingLesson, lessonReq, chapterId);
                processedLessonIds.add(existingLesson.getId());
            } else {
                // Create new lesson
                Lesson newLesson = createNewLesson(lessonReq, chapter, chapterId);
                newLessons.add(newLesson);
            }
        }

        // Add new lessons using helper method
        newLessons.forEach(chapter::addLesson);

        // Remove lessons not in the request (using helper method)
        List<Lesson> lessonsToRemove = chapter.getLessons().stream()
                .filter(lesson -> !processedLessonIds.contains(lesson.getId()))
                .toList();

        lessonsToRemove.forEach(chapter::removeLesson);

        Chapter updatedChapter = chapterRepository.save(chapter);

        log.info("Chapter {} updated successfully with {} lessons",
                updatedChapter.getId(), updatedChapter.getLessons().size());

        return chapterMapper.toChapterWithLessonsResponse(updatedChapter);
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

    private Chapter createChapterWithLessons(
            ChapterWithLessonsRequest request,
            Course course,
            int chapterOrderIndex
    ) {
        log.debug("Creating chapter: '{}' at order {}", request.getTitle(), chapterOrderIndex);

        Chapter chapter = Chapter.builder()
                .title(request.getTitle().trim())
                .orderIndex(request.getOrderIndex() != null
                        ? request.getOrderIndex()
                        : chapterOrderIndex)
                .course(course)
                .lessons(new ArrayList<>())
                .build();

        if (request.getLessons() != null && !request.getLessons().isEmpty()) {
            createLessonsForChapter(chapter, request.getLessons());

            log.debug("Created chapter '{}' with {} lessons",
                    chapter.getTitle(), chapter.getLessons().size());
        } else {
            log.debug("Created chapter '{}' without lessons", chapter.getTitle());
        }

        return chapter;
    }

    private void createLessonsForChapter(Chapter chapter, List<LessonRequest> lessonRequests) {
        for (int i = 0; i < lessonRequests.size(); i++) {
            LessonRequest lessonReq = lessonRequests.get(i);

            Lesson lesson = lessonMapper.toEntity(lessonReq);

            // Set order index (use provided or sequential)
            int lessonOrder = lessonReq.getOrderIndex() != null
                    ? lessonReq.getOrderIndex()
                    : i + 1;
            lesson.setOrderIndex(lessonOrder);

            // Normalize title
            lesson.setTitle(lessonReq.getTitle().trim());

            // Use helper method to maintain bidirectional relationship
            chapter.addLesson(lesson);
        }
    }

    private void updateExistingLesson(Lesson existingLesson, LessonRequest request, Long chapterId) {
        // Validate title uniqueness only if changed
        if (!existingLesson.getTitle().equals(request.getTitle())) {
            lessonValidator.validateTitleUniqueness(chapterId, request.getTitle(), existingLesson.getId());
        }

        lessonMapper.updateEntityFromRequest(request, existingLesson);

        if (request.getOrderIndex() != null) {
            existingLesson.setOrderIndex(request.getOrderIndex());
        }
    }

    private Lesson createNewLesson(LessonRequest request, Chapter chapter, Long chapterId) {
        lessonValidator.validateTitleUniqueness(chapterId, request.getTitle(), null);

        Lesson newLesson = lessonMapper.toEntity(request);

            // Calculate order index from current chapter lessons
            int nextOrder = chapter.getLessons().stream()
                    .mapToInt(Lesson::getOrderIndex)
                    .max()
                    .orElse(0) + 1;
            newLesson.setOrderIndex(nextOrder);

        return newLesson;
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

    private ValidationResult validateAllChaptersWithLessons(
            Course course,
            List<ChapterWithLessonsRequest> requests
    ) {
        ValidationResult result = new ValidationResult();

        if (requests == null || requests.isEmpty()) {
            result.addError("chapters", "At least one chapter is required");
            return result;
        }

        // Get existing chapter titles for duplicate checking
        Set<String> existingChapterTitles = course.getChapters().stream()
                .map(c -> c.getTitle().trim().toLowerCase())
                .collect(HashSet::new, Set::add, Set::addAll);

        // Track titles in current request
        Set<String> requestChapterTitles = new HashSet<>();

        for (int i = 0; i < requests.size(); i++) {
            ChapterWithLessonsRequest chapterReq = requests.get(i);
            String chapterIndex = String.format("chapters[%d]", i);

            validateChapter(
                    chapterReq,
                    chapterIndex,
                    existingChapterTitles,
                    requestChapterTitles,
                    result
            );
        }

        return result;
    }

    private void validateChapter(
            ChapterWithLessonsRequest chapterReq,
            String chapterIndex,
            Set<String> existingChapterTitles,
            Set<String> requestChapterTitles,
            ValidationResult result
    ) {
        // Validate chapter title
        if (chapterReq.getTitle() == null || chapterReq.getTitle().isBlank()) {
            result.addError(chapterIndex + ".title", "Chapter title is required");
            return; // Skip further validation for this chapter
        }

        String normalizedTitle = chapterReq.getTitle().trim();
        String lowerCaseTitle = normalizedTitle.toLowerCase();

        // Check duplicate in existing chapters
        if (existingChapterTitles.contains(lowerCaseTitle)) {
            result.addError(
                    chapterIndex + ".title",
                    String.format("Chapter title '%s' already exists in this course", normalizedTitle)
            );
        }

        // Check duplicate in current request
        if (!requestChapterTitles.add(lowerCaseTitle)) {
            result.addError(
                    chapterIndex + ".title",
                    String.format("Duplicate chapter title '%s' in request", normalizedTitle)
            );
        }

        // Validate order index if provided
        if (chapterReq.getOrderIndex() != null && chapterReq.getOrderIndex() < 0) {
            result.addError(
                    chapterIndex + ".orderIndex",
                    "Order index must be non-negative"
            );
        }

        // Validate lessons
        if (chapterReq.getLessons() != null && !chapterReq.getLessons().isEmpty()) {
            validateLessonsForChapter(
                    chapterReq.getLessons(),
                    chapterIndex,
                    result
            );
        }
    }

    private void validateLessonsForChapter(
            List<LessonRequest> lessons,
            String chapterIndex,
            ValidationResult result
    ) {
        Set<String> lessonTitles = new HashSet<>();
        Set<Integer> orderIndices = new HashSet<>();

        for (int i = 0; i < lessons.size(); i++) {
            LessonRequest lessonReq = lessons.get(i);
            String lessonIndex = String.format("%s.lessons[%d]", chapterIndex, i);

            // Validate lesson title
            if (lessonReq.getTitle() == null || lessonReq.getTitle().isBlank()) {
                result.addError(lessonIndex + ".title", "Lesson title is required");
                continue;
            }

            String normalizedTitle = lessonReq.getTitle().trim();
            String lowerCaseTitle = normalizedTitle.toLowerCase();

            if (!lessonTitles.add(lowerCaseTitle)) {
                result.addError(
                        lessonIndex + ".title",
                        String.format("Duplicate lesson title '%s' in chapter", normalizedTitle)
                );
            }

            // Validate lesson type
            if (lessonReq.getType() == null) {
                result.addError(lessonIndex + ".type", "Lesson type is required");
                continue;
            }

            // Validate duration
            if (lessonReq.getDuration() <= 0) {
                result.addError(lessonIndex + ".duration", "Duration must be positive");
            }

            // Validate order index if provided
            if (lessonReq.getOrderIndex() != null) {
                if (lessonReq.getOrderIndex() < 0) {
                    result.addError(
                            lessonIndex + ".orderIndex",
                            "Order index must be non-negative"
                    );
                } else if (!orderIndices.add(lessonReq.getOrderIndex())) {
                    result.addError(
                            lessonIndex + ".orderIndex",
                            String.format("Duplicate order index %d in chapter", lessonReq.getOrderIndex())
                    );
                }
            }

            // Validate content based on type
            try {
                lessonValidator.validateLessonContentForCreation(lessonReq);
            } catch (AppException e) {
                result.addError(lessonIndex + "." + getFieldFromErrorCode(e.getErrorCode()),
                        e.getMessage());
            }
        }
    }

    private String getFieldFromErrorCode(ErrorCode errorCode) {
        // Map error codes to field names
        return switch (errorCode) {
            case VIDEO_FILE_REQUIRED, YOUTUBE_URL_REQUIRED -> "videoUrl";
            case CONTENT_REQUIRED -> "content";
            default -> "content";
        };
    }
}
