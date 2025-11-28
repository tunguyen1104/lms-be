package com.project.lms.modules.course.api;

import com.project.lms.modules.course.api.dto.*;
import com.project.lms.modules.course.application.ChapterService;
import com.project.lms.modules.course.application.CourseService;
import com.project.lms.modules.course.domain.CourseStatus;
import com.project.lms.modules.course.domain.Difficulty;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/courses")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Course Management", description = "APIs for managing courses, including creation with complete content structure")
@SecurityRequirement(name = "Bearer Authentication")
public class CourseController {
    CourseService courseService;
    ChapterService chapterService;

    @Operation(
            summary = "Create complete course with content",
            description = """
                    Create a new course with its complete structure (chapters and lessons) in a single API call.
                    This is ideal for importing courses or creating full course structures at once.
                    Returns the complete table of contents with course information.
                    """
    )
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping(value = "/with-content", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createCourseWithContent(
            @Parameter(description = "Complete course data including chapters and lessons in JSON format", required = true)
            @Valid @RequestPart("course") CourseWithContentRequest request,
            @Parameter(description = "Optional thumbnail image file for the course (JPEG, PNG, max 5MB)")
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail) {

        log.info("Request to create complete course with content: {}", request.getCourse().getTitle());

        var tableOfContents = courseService.createCourseWithContent(request, thumbnail);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(tableOfContents)
                        .message("Course with complete content created successfully")
                        .build()
        );
    }

    @GetMapping("/{id}/details")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN') or hasRole('STUDENT')")
    @Operation(summary = "Get course details", description = "Retrieve detailed information about a specific course by its ID")
    public ResponseEntity<?> getCourseDetails(@PathVariable @NotNull Long id) {
        log.info("Request to get course details: {}", id);
        var courseDetail = courseService.getCourseDetail(id);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(ApiResponse.Status.SUCCESS)
                .data(courseDetail)
                .build());
    }

    @Operation(summary = "Create new course", description = "Create a new course (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createCourse(@Valid @RequestPart("request") CourseCreationRequest request,
                                          @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail) {
        log.info("Request to create course: {}", request.getTitle());

        var courseResponse = courseService.createCourse(request, thumbnail);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(courseResponse)
                        .message("Course created successfully")
                        .build()
        );
    }

    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @Operation(
            summary = "Update a course",
            description = "Update a course’s information. If a new thumbnail is provided, it will replace the old one."
    )
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateCourse(
            @PathVariable @NotNull Long id,
            @Valid @RequestPart("request") CourseUpdateRequest request,
            @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail) {
        log.info("Request to update course {}: {}", id, request.getTitle());

        var courseResponse = courseService.updateCourse(id, request, thumbnail);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(courseResponse)
                        .message("Course updated successfully")
                        .build()
        );
    }

    @Operation(summary = "Delete course", description = "Delete a course (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCourse(@PathVariable @NotNull Long id) {
        log.info("Request to delete course: {}", id);
        courseService.deleteCourse(id);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Course deleted successfully")
                        .build()
        );
    }

    @Operation(summary = "Search courses", description = "Search courses with filters and pagination")
    @GetMapping("/search")
    public ResponseEntity<?> searchCourses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "1", required = false) int pageNumber,
            @RequestParam(defaultValue = "20", required = false) int pageSize) {

        log.info("Request to search courses with filters - keyword: {}, status: {}, difficulty: {}, teacherId: {}, categoryId: {}",
                keyword, status, difficulty, teacherId, categoryId);

        var courses = courseService.searchCourses(keyword, status, difficulty, teacherId, categoryId, pageNumber, pageSize);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(courses)
                        .build()
        );
    }

    @Operation(summary = "Get top-rated courses", description = "Retrieve top-rated courses")
    @GetMapping("/top-rated")
    public ResponseEntity<?> getTopRatedCourses(
            @RequestParam(defaultValue = "10", required = false) int limit) {
        log.info("Request to get top {} rated courses", limit);

        var courses = courseService.getTopRatedCourses(limit);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(courses)
                        .build()
        );
    }

    @Operation(
            summary = "Get my courses",
            description = """
                    Retrieve the list of courses of the currently authenticated user.
                    - If the user has the role **TEACHER** → return the courses created by this teacher.
                    - If the user has the role **STUDENT** → return the courses that the student has registered for.
                    Pagination is supported.
                    """
    )
    @GetMapping("/my-courses")
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> getMyCourses(
            @RequestParam(defaultValue = "1") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {

        var courses = courseService.getMyCourses(pageNumber, pageSize);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(courses)
                        .build()
        );
    }

    @GetMapping("/my-courses-dropdown")
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    @Operation(summary = "Get compact course list for dropdown selection")
    public ResponseEntity<?> getMyCoursesDropdown() {

        var courses = courseService.getMyCoursesDropdown();
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(courses)
                        .build()
        );
    }

    @Operation(
            summary = "Reorder table of contents",
            description = """
                    Reorder chapters and lessons in a course's table of contents.
                    Allows frontend drag-and-drop functionality to update the order of chapters and their lessons.
                    Only the course teacher or admin can perform this operation.
                    """
    )
    @PutMapping("/{courseId}/reorder-toc")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> reorderTableOfContents(@PathVariable @NotNull Long courseId, @Valid @RequestBody ReorderTableOfContentsRequest request) {

        log.info("Request to reorder table of contents for course: {}", courseId);

        courseService.reorderTableOfContents(courseId, request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Table of contents reordered successfully")
                        .build()
        );
    }

    @PutMapping("/{courseId}/curriculum")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> updateCourseCurriculum(
            @PathVariable Long courseId,
            @RequestBody @Valid @NotNull CurriculumRequest request
    ) {
        var response = chapterService.saveChaptersWithLessons(courseId, request.getChapters());
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(response)
                        .build());
    }

    @GetMapping("/{courseId}")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN') or hasRole('STUDENT')")
    public ResponseEntity<?> getCourseCurriculum(@PathVariable Long courseId) {
        var response = courseService.getCourseCurriculum(courseId);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(response)
                        .build());
    }

    @PutMapping("/published/{courseId}")
    @PreAuthorize("hasRole('TEACHER') or hasRole('ADMIN') or hasRole('STUDENT')")
    public ResponseEntity<?> publishedCourse(@PathVariable Long courseId) {
        var response = courseService.publishedCourse(courseId);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(response)
                        .build());
    }
}
