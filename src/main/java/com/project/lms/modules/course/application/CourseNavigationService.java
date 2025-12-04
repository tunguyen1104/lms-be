package com.project.lms.modules.course.application;

import com.project.lms.modules.course.api.dto.CourseResponse;
import com.project.lms.modules.course.api.dto.LessonResponse;
import com.project.lms.modules.course.api.dto.TableOfContentsResponse;
import com.project.lms.modules.course.domain.*;
import com.project.lms.modules.course.mapper.CourseMapper;
import com.project.lms.modules.course.mapper.LessonMapper;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.file.api.dto.FileResponse;
import com.project.lms.modules.file.domain.FileManagement;
import com.project.lms.modules.file.mapper.FileMapper;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRole;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class CourseNavigationService {

    CourseRepository courseRepository;
    ChapterRepository chapterRepository;
    LessonRepository lessonRepository;
    EnrollmentRepository enrollmentRepository;
    AuthenticationFacade authenticationFacade;
    CourseMapper courseMapper;
    LessonMapper lessonMapper;
    LessonMaterialRepository lessonMaterialRepository;
    FileMapper fileMapper;

    /**
     * Check user permission and get table of contents
     * Permission logic:
     * - ADMIN/TEACHER: Full access
     * - STUDENT: Only access to enrolled courses with APPROVED status
     * - Course must be PUBLISHED
     */
    @Transactional(readOnly = true)
    public TableOfContentsResponse checkPermissionAccountToNavigation(Long courseId) {
        log.info("Checking permission for course navigation: courseId={}", courseId);

        // Get course
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Get current user
        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        AccessLevelEnum accessLevel = determineAccessLevel(course, currentUser, roleName);

        if (accessLevel == AccessLevelEnum.NO_ACCESS) {
            log.warn("User {} has no access to course {}", currentUser.getId(), courseId);
            throw new AppException(ErrorCode.FORBIDDEN);
        }
        
        // Fetch course with chapters (first query)
        if (accessLevel == AccessLevelEnum.FULL_ACCESS) {
            course = courseRepository.findByIdWithFullHierarchy(courseId)
                    .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        } else {
            course = courseRepository.findCourseStatusByIdWithFullHierarchy(courseId, CourseStatus.PUBLISHED)
                    .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        }

        // Fetch lessons for all chapters (second query to avoid MultipleBagFetchException)
        List<Chapter> chaptersWithLessons = chapterRepository.findAllByCourseIdWithLessonsOrderByOrderIndexAsc(courseId);
        course.setChapters(chaptersWithLessons);
        
        return buildTableOfContents(course, currentUser, accessLevel);
    }

    /**
     * Determine user's access level to the course
     */
    private AccessLevelEnum determineAccessLevel(Course course, User user, String roleName) {
        // Admin and Teacher have full access
        if (UserRole.ADMIN.name().equals(roleName) || UserRole.TEACHER.name().equals(roleName)) {
            log.debug("User {} has FULL_ACCESS as {}", user.getId(), roleName);
            return AccessLevelEnum.FULL_ACCESS;
        }

        // For students, check enrollment
        if (UserRole.STUDENT.name().equals(roleName)) {
            // Course must be published for students
            if (course.getStatus() != CourseStatus.PUBLISHED) {
                log.debug("Course {} is not published, student {} has NO_ACCESS", course.getId(), user.getId());
                return AccessLevelEnum.NO_ACCESS;
            }

            // Check if student is enrolled with APPROVED status
            boolean isEnrolled = enrollmentRepository.existsByCourseIdAndStudentIdAndStatus(course.getId(), user.getId(), Enrollment.Status.APPROVED);
            
            if (isEnrolled) {
                log.debug("Student {} is enrolled in course {}, has ENROLLED_STUDENT access", user.getId(), course.getId());
                return AccessLevelEnum.ENROLLED_STUDENT;
            } else {
                log.debug("Student {} is not enrolled in course {}, has NO_ACCESS", user.getId(), course.getId());
                return AccessLevelEnum.NO_ACCESS;
            }
        }

        return AccessLevelEnum.NO_ACCESS;
    }

    private TableOfContentsResponse buildTableOfContents(Course course, User user, AccessLevelEnum accessLevel) {
        log.debug("Building table of contents for course: {}", course.getId());

        // Map course to response
        CourseResponse courseResponse = courseMapper.toResponse(course);

        // Get all chapters sorted by orderIndex
        List<Chapter> chapters = course.getChapters().stream()
                .sorted(Comparator.comparing(Chapter::getOrderIndex))
                .toList();

        // Build chapter table of contents
        List<TableOfContentsResponse.ChapterTableOfContents> chapterTOCs = chapters.stream()
                .map(chapter -> buildChapterTableOfContents(chapter, accessLevel))
                .collect(Collectors.toList());

        long enrolledCount = enrollmentRepository.countByCourseIdAndEnrollmentStatus(course.getId(), Enrollment.Status.APPROVED);

        if (user.getRole().getName().equals(UserRole.STUDENT.name())) {
            Optional<Enrollment> enrollment = enrollmentRepository.findByCourseIdAndStudentId(
                    course.getId(), user.getId());
            enrollment.ifPresent(value -> courseResponse.setEnrollmentStatus(value.getStatus()));
        }

        return TableOfContentsResponse.builder()
                .courseResponse(courseResponse)
                .chapters(chapterTOCs)
                .enrolledCount(enrolledCount)
                .build();
    }

    private TableOfContentsResponse.ChapterTableOfContents buildChapterTableOfContents(
            Chapter chapter, AccessLevelEnum accessLevel) {

        List<Lesson> lessons = chapter.getLessons().stream()
                .sorted(Comparator.comparing(Lesson::getOrderIndex))
                .toList();

        int totalDuration = lessons.stream()
                .mapToInt(Lesson::getDuration)
                .sum();

        List<LessonResponse> lessonTOCs = lessons.stream()
                .map(this::buildLessonTableOfContents)
                .collect(Collectors.toList());

        return TableOfContentsResponse.ChapterTableOfContents.builder()
                .id(chapter.getId())
                .title(chapter.getTitle())
                .orderIndex(chapter.getOrderIndex())
                .lessonCount(lessons.size())
                .totalDuration(totalDuration)
                .lessons(lessonTOCs)
                .build();
    }

    private LessonResponse buildLessonTableOfContents(Lesson lesson) {
        List<LessonMaterial> lessonMaterials = lessonMaterialRepository.findByLessonIdWithFile(lesson.getId());

        log.info("Found {} material(s) for lesson ID: {}", lessonMaterials.size(), lesson.getId());
        List<FileResponse> files = lessonMaterials.stream()
                .map(lessonMaterial -> {
                    FileManagement file = lessonMaterial.getFile();
                    return fileMapper.toFileResponse(file);
                })
                .collect(Collectors.toList());

        return LessonResponse.builder()
                .id(lesson.getId())
                .title(lesson.getTitle())
                .type(lesson.getType())
                .description(lesson.getDescription())
                .videoUrl(lesson.getVideoUrl())
                .orderIndex(lesson.getOrderIndex())
                .content(lesson.getContent())
                .duration(lesson.getDuration())
                .createdAt(lesson.getCreatedAt())
                .updatedAt(lesson.getUpdatedAt())
                .materials(files)
                .build();
    }

    /**
     * Get next lesson in the course sequence
     * Navigation logic:
     * 1. Find next lesson in same chapter (by orderIndex)
     * 2. If no next lesson in chapter, get first lesson of next chapter
     */
    @Transactional(readOnly = true)
    public LessonResponse getNextLesson(Long lessonId, Long courseId) {
        log.info("Getting next lesson: lessonId={}, courseId={}", lessonId, courseId);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Get current user and check permissions
        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        AccessLevelEnum accessLevel = determineAccessLevel(course, currentUser, roleName);

        if (accessLevel == AccessLevelEnum.NO_ACCESS) {
            log.warn("User {} has no access to course {} for navigation", currentUser.getId(), courseId);
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        // Verify the lesson belongs to the specified course (single query check)
        if (!lessonRepository.existsByIdAndCourseId(lessonId, courseId)) {
            log.warn("Lesson {} does not belong to course {}", lessonId, courseId);
            throw new AppException(ErrorCode.LESSON_NOT_IN_COURSE);
        }

        // Get current lesson
        Lesson currentLesson = lessonRepository.findByIdWithChapters(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        // Try to find next lesson in same chapter
        List<Lesson> nextLessonsInChapter = lessonRepository
                .findByChapterIdAndOrderIndexGreaterThanOrderByOrderIndexAsc(
                        currentLesson.getChapter().getId(),
                        currentLesson.getOrderIndex()
                );

        if (!nextLessonsInChapter.isEmpty()) {
            log.debug("Found next lesson in same chapter: {}", nextLessonsInChapter.get(0).getId());
            return lessonMapper.toResponse(nextLessonsInChapter.get(0));
        }

        // No next lesson in current chapter, try next chapter
        List<Chapter> nextChapters = chapterRepository
                .findByCourseIdAndOrderIndexGreaterThanOrderByOrderIndexAsc(
                        courseId,
                        currentLesson.getChapter().getOrderIndex()
                );

        // Find first lesson in next chapter
        for (Chapter nextChapter : nextChapters) {
            List<Lesson> lessonsInNextChapter = nextChapter.getLessons().stream()
                    .sorted(Comparator.comparing(Lesson::getOrderIndex))
                    .toList();

            if (!lessonsInNextChapter.isEmpty()) {
                log.debug("Found first lesson in next chapter: {}", lessonsInNextChapter.get(0).getId());
                return lessonMapper.toResponse(lessonsInNextChapter.get(0));
            }
        }

        log.debug("No next lesson found for lessonId={}", lessonId);
        return null;
    }

    /**
     * Get previous lesson in the course sequence
     * Navigation logic:
     * 1. Find previous lesson in same chapter (by orderIndex)
     * 2. If no previous lesson in chapter, get last lesson of previous chapter
     */
    @Transactional(readOnly = true)
    public LessonResponse getPreviousLesson(Long lessonId, Long courseId) {
        log.info("Getting previous lesson: lessonId={}, courseId={}", lessonId, courseId);

        // Get course and verify it exists
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Get current user and check permissions
        User currentUser = authenticationFacade.getAuthenticatedUser();
        String roleName = currentUser.getRole().getName().toUpperCase();

        AccessLevelEnum accessLevel = determineAccessLevel(course, currentUser, roleName);

        if (accessLevel == AccessLevelEnum.NO_ACCESS) {
            log.warn("User {} has no access to course {} for navigation", currentUser.getId(), courseId);
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        // Verify the lesson belongs to the specified course (single query check)
        if (!lessonRepository.existsByIdAndCourseId(lessonId, courseId)) {
            log.warn("Lesson {} does not belong to course {}", lessonId, courseId);
            throw new AppException(ErrorCode.LESSON_NOT_IN_COURSE);
        }

        // Get current lesson
        Lesson currentLesson = lessonRepository.findByIdWithChapters(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));

        // Get all lessons in current chapter sorted by orderIndex descending
        List<Lesson> lessonsInChapter = lessonRepository
                .findByChapterIdAndOrderIndexLessThanOrderByOrderIndexDesc(
                        currentLesson.getChapter().getId(),
                        currentLesson.getOrderIndex()
                );

        if (!lessonsInChapter.isEmpty()) {
            log.debug("Found previous lesson in same chapter: {}", lessonsInChapter.get(0).getId());
            return lessonMapper.toResponse(lessonsInChapter.get(0));
        }

        // No previous lesson in current chapter, try previous chapter
        List<Chapter> allChapters = chapterRepository
                .findByCourseIdAndOrderIndexLessThanOrderByOrderIndexDesc(
                        courseId,
                        currentLesson.getChapter().getOrderIndex()
                );
        // Find last lesson in previous chapter
        for (Chapter prevChapter : allChapters) {
            List<Lesson> lessonsInPrevChapter = prevChapter.getLessons().stream()
                    .sorted(Comparator.comparing(Lesson::getOrderIndex).reversed())
                    .toList();

            if (!lessonsInPrevChapter.isEmpty()) {
                log.debug("Found last lesson in previous chapter: {}", lessonsInPrevChapter.get(0).getId());
                return lessonMapper.toResponse(lessonsInPrevChapter.get(0));
            }
        }

        log.debug("No previous lesson found for lessonId={}", lessonId);
        return null;
    }
}