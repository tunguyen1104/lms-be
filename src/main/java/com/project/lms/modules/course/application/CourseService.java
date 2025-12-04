package com.project.lms.modules.course.application;

import com.project.lms.modules.course.api.dto.*;
import com.project.lms.modules.course.domain.*;
import com.project.lms.modules.course.mapper.ChapterMapper;
import com.project.lms.modules.course.mapper.CourseMapper;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.file.application.FileService;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRepository;
import com.project.lms.modules.user.domain.UserRole;
import com.project.lms.shared.api.PageResponse;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.enums.DefaultUrl;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class CourseService {

    CourseRepository courseRepository;
    CategoryRepository categoryRepository;
    ChapterRepository chapterRepository;
    LessonRepository lessonRepository;
    CourseMapper courseMapper;
    UserRepository userRepository;
    AuthenticationFacade authenticationFacade;
    FileService fileService;
    LessonService lessonService;
    ChapterMapper chapterMapper;
    EnrollmentRepository enrollmentRepository;

    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    @Transactional
    public CourseResponse createCourse(CourseCreationRequest request, MultipartFile file) {
        log.info("Creating new course: {}", request.getTitle());

        // Check if title already exists
        if (courseRepository.existsByTitle(request.getTitle())) {
            throw new AppException(ErrorCode.COURSE_TITLE_EXISTED);
        }

        userRepository.findById(request.getTeacherId())
                .orElseThrow(() -> new AppException(ErrorCode.TEACHER_NOT_FOUND));

        // handle thumbnail
        String thumbnailUrl = DefaultUrl.COURSE_THUMBNAIL.getURL();
        if (file != null && !file.isEmpty()) {
            thumbnailUrl = fileService.uploadThumbnailCourse(file);
        }

        // Map request to entity
        Course course = courseMapper.toEntity(request);
        course.setThumbnailUrl(thumbnailUrl);

        // Set categories if provided
        if (request.getCategoryIds() != null && !request.getCategoryIds().isEmpty()) {
            Set<Category> categories = validateAndGetCategories(request.getCategoryIds());
            course.setCategories(categories);
        }

        // Save course
        Course savedCourse = courseRepository.save(course);

        log.info("Course created successfully with ID: {}", savedCourse.getId());
        return courseMapper.toResponse(savedCourse);
    }

    private void checkCoursePermission(Course course) {
        User user = authenticationFacade.getAuthenticatedUser();
        boolean isAdmin = user.getRole().getName().equals(UserRole.ADMIN.name());
        boolean isOwner = isAdmin || course.getTeacherId().equals(user.getId());

        if (!isOwner) {
            throw new AppException(ErrorCode.COURSE_ACCESS_DENIED);
        }
    }

    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    @Transactional
    public CourseResponse updateCourse(Long id, CourseUpdateRequest request, MultipartFile file) {
        log.info("Updating course {}: {}", id, request.getTitle());

        Course existingCourse = courseRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        this.checkCoursePermission(existingCourse);

        // Check if title already exists (excluding current course)
        if (!existingCourse.getTitle().equals(request.getTitle()) &&
                courseRepository.existsByTitleAndIdNot(request.getTitle(), id)) {
            throw new AppException(ErrorCode.COURSE_TITLE_EXISTED);
        }

        // handle thumbnail
        this.handleThumbnailUpdate(existingCourse, file);

        // Update entity from request
        courseMapper.updateEntityFromRequest(request, existingCourse);

        // Update categories if provided
        if (request.getCategoryIds() != null) {
            if (request.getCategoryIds().isEmpty()) {
                existingCourse.getCategories().clear();
            } else {
                Set<Category> categories = validateAndGetCategories(request.getCategoryIds());
                existingCourse.setCategories(categories);
            }
        }

        // Save updated course
        Course updatedCourse = courseRepository.save(existingCourse);

        // Convert to response and set teacher name
        CourseResponse response = courseMapper.toResponse(updatedCourse);

        log.info("Course updated successfully: {}", id);
        return response;
    }

    private void handleThumbnailUpdate(Course course, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }
        if (course.getThumbnailUrl() != null && !course.getThumbnailUrl().isEmpty()) {
            fileService.deleteFile(course.getThumbnailUrl());
            log.info("Deleted old thumbnail for course {}", course.getId());
        }

        String newThumbnailUrl = fileService.uploadThumbnailCourse(file);
        course.setThumbnailUrl(newThumbnailUrl);
        log.info("Uploaded new thumbnail for course {}: {}", course.getId(), newThumbnailUrl);
    }


    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    @Transactional
    public void deleteCourse(Long id) {
        log.info("Disable course: {}", id);

        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        this.checkCoursePermission(course);
        course.setStatus(CourseStatus.DRAFT);
        courseRepository.save(course);
        log.info("Course disable successfully: {}", id);
    }

    @Transactional(readOnly = true)
    public PageResponse<List<CourseResponse>> searchCourses(String keyword, CourseStatus status, Difficulty difficulty, Long teacherId, Long categoryId, int pageNumber, int pageSize) {
        log.info("Searching courses with keyword: {}, status: {}, difficulty: {}, teacherId: {}", keyword, status, difficulty, teacherId);

        Pageable pageable = PageRequest.of(Math.max(0, pageNumber - 1), pageSize, Sort.by("createdAt").descending());
        Page<Course> coursePage;
        User user = authenticationFacade.getAuthenticatedUser();
        if (user.getRole().getName().equals(UserRole.ADMIN.name())) {
            coursePage = courseRepository.searchCourses(keyword, status, difficulty, teacherId, categoryId, pageable);
        } else {
            coursePage = courseRepository.searchCourses(keyword, status, difficulty, teacherId, categoryId, pageable);
        }
        
        List<CourseResponse> courseResponses = coursePage.getContent()
                .stream()
                .map(courseMapper::toResponse)
                .toList();

        if (user.getRole().getName().equals(UserRole.STUDENT.name())) {
            Set<Long> courseIds = courseResponses.stream()
                    .map(CourseResponse::getId)
                    .collect(Collectors.toSet());

            List<Enrollment> enrollments = enrollmentRepository.findAllByCourseIdInAndStudentId(
                    courseIds, user.getId());

            Map<Long, Enrollment.Status> enrollmentMap = enrollments.stream()
                    .collect(Collectors.toMap(
                            e -> e.getCourse().getId(),
                            Enrollment::getStatus
                    ));

            courseResponses.forEach(courseResponse -> courseResponse.setEnrollmentStatus(enrollmentMap.getOrDefault(courseResponse.getId(), null)));
        }
        
        return PageResponse.<List<CourseResponse>>builder()
                .pageNumber(coursePage.getNumber() + 1) // convert back to 1-based
                .pageSize(coursePage.getSize())
                .totalPage(coursePage.getTotalPages())
                .totalElements(coursePage.getTotalElements())
                .items(courseResponses)
                .build();
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getTopRatedCourses(int limit) {
        log.info("Retrieving top {} rated courses", limit);

        Pageable pageable = PageRequest.of(0, limit);
        List<Course> courses = courseRepository.findTopRatedCourses(pageable);

        return courses.stream()
                .map(courseMapper::toResponse)
                .collect(Collectors.toList());
    }

    private Set<Category> validateAndGetCategories(Set<Long> categoryIds) {
        List<Category> categories = categoryRepository.findAllById(categoryIds);
        Set<Long> foundIds = categories.stream()
                .map(Category::getId)
                .collect(Collectors.toSet());

        if (!foundIds.containsAll(categoryIds)) {
            throw new AppException(ErrorCode.CATEGORY_NOT_FOUND);
        }

        return new HashSet<>(categories);
    }

    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public Page<CourseResponse> getMyCourses(int pageNumber, int pageSize) {
        User user = authenticationFacade.getAuthenticatedUser();

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by("createdAt").descending());
        Page<Course> coursePage;

        if (user.getRole().getName().equals(UserRole.TEACHER.name())) {
            coursePage = courseRepository.findByTeacherId(user.getId(), pageable);
            log.info("Retrieved {} courses for teacher {}", coursePage.getTotalElements(), user.getId());
        } else {
            coursePage = courseRepository.findEnrolledCoursesByStudentIdAndEnrollmentStatus(user.getId(), Enrollment.Status.APPROVED, pageable);
            log.info("Retrieved {} enrolled courses for student {}", coursePage.getTotalElements(), user.getId());
        }

        return coursePage.map(courseMapper::toResponse);
    }

    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public List<CourseSelectResponse> getMyCoursesDropdown() {
        User user = authenticationFacade.getAuthenticatedUser();
        List<CourseSelectResponse> courses;
        if (user.getRole().getName().equals(UserRole.TEACHER.name())) {
            courses = courseRepository.findCourseIdsAndTitlesByTeacher(user.getId());
        } else {
            courses = courseRepository.findEnrolledCoursesByStudentIdAndEnrollmentStatus(user.getId(), Enrollment.Status.APPROVED);
        }
        return courses;
    }

    /**
     * Reorder entire Table of Contents (chapters and lessons) for a course
     * This allows drag-and-drop reordering from frontend
     * Optimized to avoid N+1 queries by batch loading and updating
     */
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    @Transactional
    public void reorderTableOfContents(Long courseId, ReorderTableOfContentsRequest request) {
        log.info("Reordering table of contents for course: {}", courseId);

        // Verify course exists and user has permission
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        this.checkCoursePermission(course);

        // Extract all chapter IDs and lesson IDs from request
        Set<Long> chapterIds = request.getChapters().stream()
                .map(ReorderTableOfContentsRequest.ChapterOrder::getChapterId)
                .collect(Collectors.toSet());

        Set<Long> lessonIds = request.getChapters().stream()
                .filter(ch -> ch.getLessons() != null && !ch.getLessons().isEmpty())
                .flatMap(ch -> ch.getLessons().stream())
                .map(ReorderTableOfContentsRequest.LessonOrder::getLessonId)
                .collect(Collectors.toSet());

        // Batch load all chapters at once
        List<Chapter> chapters = chapterRepository.findAllByIdWithCourse(chapterIds);

        // Validate all chapters exist
        if (chapters.size() != chapterIds.size()) {
            throw new AppException(ErrorCode.CHAPTER_NOT_FOUND);
        }

        // Create chapter ID
        var chapterMap = chapters.stream()
                .collect(Collectors.toMap(Chapter::getId, ch -> ch));

        // Validate all chapters belong to the course
        for (Chapter chapter : chapters) {
            if (!chapter.getCourse().getId().equals(courseId)) {
                throw new AppException(ErrorCode.CHAPTER_ACCESS_DENIED);
            }
        }

        // Batch load all lessons at once
        List<Lesson> lessons = lessonIds.isEmpty() ?
                List.of() : lessonRepository.findAllByIdWithChapter(lessonIds);

        // Validate all lessons exist
        if (!lessonIds.isEmpty() && lessons.size() != lessonIds.size()) {
            throw new AppException(ErrorCode.LESSON_NOT_FOUND);
        }

        // Create lesson ID
        var lessonMap = lessons.stream()
                .collect(Collectors.toMap(Lesson::getId, l -> l));

        // Validate all lessons belong to their respective chapters
        for (ReorderTableOfContentsRequest.ChapterOrder chapterOrder : request.getChapters()) {
            if (chapterOrder.getLessons() != null && !chapterOrder.getLessons().isEmpty()) {
                for (ReorderTableOfContentsRequest.LessonOrder lessonOrder : chapterOrder.getLessons()) {
                    Lesson lesson = lessonMap.get(lessonOrder.getLessonId());
                    if (lesson != null && !lesson.getChapter().getId().equals(chapterOrder.getChapterId())) {
                        throw new AppException(ErrorCode.LESSON_ACCESS_DENIED);
                    }
                }
            }
        }

        // Update chapter order indexes in memory
        for (ReorderTableOfContentsRequest.ChapterOrder chapterOrder : request.getChapters()) {
            Chapter chapter = chapterMap.get(chapterOrder.getChapterId());
            if (chapter != null) {
                chapter.setOrderIndex(chapterOrder.getOrderIndex());
            }
        }

        // Update lesson order indexes in memory
        for (ReorderTableOfContentsRequest.ChapterOrder chapterOrder : request.getChapters()) {
            if (chapterOrder.getLessons() != null && !chapterOrder.getLessons().isEmpty()) {
                for (ReorderTableOfContentsRequest.LessonOrder lessonOrder : chapterOrder.getLessons()) {
                    Lesson lesson = lessonMap.get(lessonOrder.getLessonId());
                    if (lesson != null) {
                        lesson.setOrderIndex(lessonOrder.getOrderIndex());
                    }
                }
            }
        }

        chapterRepository.saveAll(chapters);

        if (!lessons.isEmpty()) {
            lessonRepository.saveAll(lessons);
        }

        log.info("Successfully reordered {} chapter(s) and {} lesson(s) for course {}",
                chapters.size(), lessons.size(), courseId);
    }

    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    @Transactional
    public TableOfContentsResponse createCourseWithContent(CourseWithContentRequest request, MultipartFile thumbnailFile) {

        log.info("Creating complete course with content: {}", request.getCourse().getTitle());

        // Create the base course using existing createCourse logic
        CourseResponse courseResponse = createCourse(request.getCourse(), thumbnailFile);
        log.info("Base course created with ID: {}", courseResponse.getId());

        // Early return if no chapters provided
        if (request.getChapters() == null || request.getChapters().isEmpty()) {
            log.info("No chapters provided, returning course without content");
            return TableOfContentsResponse.builder()
                    .courseResponse(courseResponse)
                    .enrolledCount(0L)
                    .chapters(List.of())
                    .build();
        }

        List<Chapter> chapters = new ArrayList<>();
        List<ChapterWithLessonsRequest> chapterRequests = request.getChapters();

        // Get course entity once
        Course course = courseRepository.findById(courseResponse.getId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Pre-calculate chapter order indexes (0, 1, 2, ...)
        for (int i = 0; i < chapterRequests.size(); i++) {
            ChapterWithLessonsRequest chapterReq = chapterRequests.get(i);

            // Validate chapter title uniqueness
            if (chapterRepository.existsByTitleAndCourse_Id(chapterReq.getTitle(), course.getId())) {
                throw new AppException(ErrorCode.CHAPTER_TITLE_EXISTED);
            }

            Chapter chapter = Chapter.builder()
                    .title(chapterReq.getTitle())
                    .course(course)
                    .orderIndex(i) // Pre-calculated order
                    .build();
            chapters.add(chapter);
        }

        // Batch save all chapters
        List<Chapter> savedChapters = chapterRepository.saveAll(chapters);
        log.info("Batch created {} chapters for course {}", savedChapters.size(), courseResponse.getId());

        // Batch create all lessons at once
        List<Lesson> allLessons = new ArrayList<>();

        for (int chapterIndex = 0; chapterIndex < savedChapters.size(); chapterIndex++) {
            Chapter savedChapter = savedChapters.get(chapterIndex);
            ChapterWithLessonsRequest chapterReq = chapterRequests.get(chapterIndex);

            if (chapterReq.getLessons() != null && !chapterReq.getLessons().isEmpty()) {
                List<LessonRequest> lessonRequests = chapterReq.getLessons();

                // Pre-calculate lesson order indexes within this chapter
                for (int lessonIndex = 0; lessonIndex < lessonRequests.size(); lessonIndex++) {
                    LessonRequest lessonReq = lessonRequests.get(lessonIndex);

                    // Validate lesson title uniqueness within chapter
                    if (lessonRepository.existsByTitleAndChapter_Id(lessonReq.getTitle(), savedChapter.getId())) {
                        throw new AppException(ErrorCode.LESSON_TITLE_EXISTED);
                    }

                    // Validate lesson content based on type
                    lessonService.validateLessonContent(lessonReq, null);

                    // Create lesson entity
                    Lesson lesson = Lesson.builder()
                            .title(lessonReq.getTitle())
                            .description(lessonReq.getDescription())
                            .type(lessonReq.getType())
                            .duration(lessonReq.getDuration())
                            .content(lessonReq.getContent())
                            .videoUrl(lessonReq.getVideoUrl())
                            .chapter(savedChapter)
                            .orderIndex(lessonIndex)
                            .build();

                    allLessons.add(lesson);
                }
            }
        }

        // Batch save all lessons
        List<Lesson> savedLessons = allLessons.isEmpty() ? List.of() : lessonRepository.saveAll(allLessons);
        log.info("Batch created {} lessons for {} chapters", savedLessons.size(), savedChapters.size());

        // Group saved lessons by chapter ID for efficient lookup
        var lessonsByChapterId = savedLessons.stream()
                .collect(Collectors.groupingBy(
                        lesson -> lesson.getChapter().getId(),
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list -> {
                                    list.sort(Comparator.comparingInt(Lesson::getOrderIndex));
                                    return list;
                                }
                        )
                ));

        // Build response structure
        List<TableOfContentsResponse.ChapterTableOfContents> chaptersResponse = new ArrayList<>();

        for (Chapter savedChapter : savedChapters) {
            List<LessonResponse> lessonsResponse = new ArrayList<>();
            int chapterDuration = 0;

            // Get lessons for this chapter from the grouped map
            List<Lesson> chapterLessons = lessonsByChapterId.getOrDefault(savedChapter.getId(), List.of());
            for (Lesson savedLesson : chapterLessons) {
                lessonsResponse.add(LessonResponse.builder()
                        .id(savedLesson.getId())
                        .title(savedLesson.getTitle())
                        .type(savedLesson.getType())
                        .description(savedLesson.getDescription())
                        .videoUrl(savedLesson.getVideoUrl())
                        .orderIndex(savedLesson.getOrderIndex())
                        .content(savedLesson.getContent())
                        .duration(savedLesson.getDuration())
                        .createdAt(savedLesson.getCreatedAt())
                        .updatedAt(savedLesson.getUpdatedAt())
                        .build());

                chapterDuration += savedLesson.getDuration();
            }

            chaptersResponse.add(TableOfContentsResponse.ChapterTableOfContents.builder()
                    .id(savedChapter.getId())
                    .title(savedChapter.getTitle())
                    .orderIndex(savedChapter.getOrderIndex())
                    .lessons(lessonsResponse)
                    .lessonCount(lessonsResponse.size())
                    .totalDuration(chapterDuration)
                    .build());
        }

        // Build final response
        TableOfContentsResponse response = TableOfContentsResponse.builder()
                .courseResponse(courseResponse)
                .enrolledCount(0L) // New course, no enrollments yet
                .chapters(chaptersResponse)
                .build();

        log.info("Successfully created course {} with {} chapters and {} lessons (optimized batch creation)",
                courseResponse.getId(), savedChapters.size(), savedLessons.size());

        return response;
    }

    @Transactional(readOnly = true)
    public List<ChapterWithLessonsResponse> getCourseCurriculum(Long courseId) {
        log.info("Retrieving curriculum for course: {}", courseId);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        List<Chapter> chapters = chapterRepository.findAllByCourseIdWithLessonsOrderByOrderIndexAsc(courseId);

        var curriculum = chapters.stream()
                .map(chapterMapper::toChapterWithLessonsResponse)
                .collect(Collectors.toList());

        log.info("Curriculum retrieved with {} chapters for course {}", curriculum.size(), courseId);
        return curriculum;
    }

    @Transactional
    public PublishedResponse publishedCourse(Long courseId) {
        log.info("Publishing course: {}", courseId);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        this.checkCoursePermission(course);

        if (course.getStatus() == CourseStatus.PUBLISHED) {
            log.warn("Course {} is already published", courseId);
            return PublishedResponse.builder()
                    .courseId(courseId)
                    .courseStatus(course.getStatus())
                    .message("Course is already published")
                    .status(false)
                    .build();
        }

//        // Additional validations before publishing
//        if (course.getCategories() == null || course.getCategories().isEmpty()) {
//            throw new AppException(ErrorCode.COURSE_MUST_HAVE_CATEGORY);
//        }

        List<Chapter> chapters = chapterRepository.findAllByCourseId(courseId);
        if (chapters.isEmpty()) {
            throw new AppException(ErrorCode.COURSE_MUST_HAVE_CHAPTERS);
        }

        for (Chapter chapter : chapters) {
            List<Lesson> lessons = lessonRepository.findAllByChapterId(chapter.getId());
            if (lessons.isEmpty()) {
                throw new AppException(ErrorCode.CHAPTER_MUST_HAVE_LESSONS);
            }
        }

        // All validations passed, publish the course
        course.setStatus(CourseStatus.PUBLISHED);
        courseRepository.save(course);

        log.info("Course {} published successfully", courseId);
        return PublishedResponse.builder()
                .courseId(courseId)
                .courseStatus(course.getStatus())
                .status(true)
                .message("Course published successfully")
                .build();
    }

    @Transactional(readOnly = true)
    public CourseDetailResponse getCourseDetail(Long courseId) {
        log.info("Retrieving detailed information for course: {}", courseId);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        var teacher = userRepository.findById(course.getTeacherId())
                .orElseThrow(() -> new AppException(ErrorCode.TEACHER_NOT_FOUND));

        InstructorResponse instructorResponse = InstructorResponse.builder()
                .name(teacher.getFullName())
                .courses(courseRepository.countByTeacherId(teacher.getId()))
                .bio(teacher.getBio())
                .avatarUrl(teacher.getAvatarUrl() != null ? teacher.getAvatarUrl() : DefaultUrl.DEFAULT_URL.getURL())
                .build();

        List<Chapter> chapters = chapterRepository.findAllByCourseIdWithLessonsOrderByOrderIndexAsc(courseId);

        var chapterDetails = chapters.stream()
                .map(this::toChapterDetailResponse)
                .collect(Collectors.toList());

        CourseDetailResponse response = CourseDetailResponse.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .difficulty(course.getDifficulty().name())
                .thumbnailUrl(course.getThumbnailUrl() != null ? course.getThumbnailUrl() : DefaultUrl.COURSE_THUMBNAIL.getURL())
                .price(course.getPrice())
                .rating(course.getRating())
                .students(enrollmentRepository.countByCourseIdAndEnrollmentStatus(courseId, Enrollment.Status.APPROVED))
                .chapters(chapterDetails)
                .instructor(instructorResponse)
                .build();

        log.info("Detailed information retrieved for course: {}", courseId);
        return response;
    }

    private ChapterDetailResponse toChapterDetailResponse(Chapter chapter) {
        var lessonDetails = chapter.getLessons().stream()
                .sorted(Comparator.comparingInt(Lesson::getOrderIndex))
                .map(this::toLessonPreview)
                .collect(Collectors.toList());

        Long durations = chapter.getLessons().stream()
                .mapToLong(Lesson::getDuration)
                .sum();

        return ChapterDetailResponse.builder()
                .title(chapter.getTitle())
                .lectures(lessonDetails.size())
                .durationInMinutes(durations)
                .lessons(lessonDetails)
                .build();
    }

    private LessonPreview toLessonPreview(Lesson lesson) {
        return LessonPreview.builder()
                .title(lesson.getTitle())
                .type(lesson.getType().toString())
                .durationInMinutes(lesson.getDuration())
                .isFree(false)
                .build();
    }
}