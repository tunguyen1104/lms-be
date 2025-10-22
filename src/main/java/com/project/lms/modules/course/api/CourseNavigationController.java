package com.project.lms.modules.course.api;

import com.project.lms.modules.course.application.CourseNavigationService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/courses/{courseId}/navigation")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Course Navigation", description = "APIs for course table of contents and navigation")
public class CourseNavigationController {
    
    CourseNavigationService courseNavigationService;
    
    @Operation(summary = "Get course table of contents", description = "Get complete table of contents for a course")
    @GetMapping("/table-of-contents")
    public ResponseEntity<?> getTableOfContents(
            @PathVariable Long courseId) {
        log.info("Request to get table of contents for course: {}", courseId);

        var tableOfContents = courseNavigationService.checkPermissionAccountToNavigation(courseId);
        
        return ResponseEntity.ok(
                    ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(tableOfContents)
                        .build()
        );
    }

    @Operation(summary = "Get next lesson",
               description = "Get the next lesson in the course sequence")
    @GetMapping("/lessons/{lessonId}/next")
    public ResponseEntity<?> getNextLesson(
            @PathVariable Long courseId,
            @PathVariable Long lessonId) {
        log.info("Request to get next lesson after: {} in course: {}", lessonId, courseId);

        var nextLesson = courseNavigationService.getNextLesson(lessonId, courseId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(nextLesson)
                        .message(nextLesson != null ? "Next lesson found" : "No next lesson available")
                        .build()
        );
    }

    @Operation(summary = "Get previous lesson", description = "Get the previous lesson in the course sequence")
    @GetMapping("/lessons/{lessonId}/previous")
    public ResponseEntity<?> getPreviousLesson(@PathVariable Long courseId, @PathVariable Long lessonId) {
        log.info("Request to get previous lesson before: {} in course: {}", lessonId, courseId);

        var previousLesson = courseNavigationService.getPreviousLesson(lessonId, courseId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(previousLesson)
                        .message(previousLesson != null ? "Previous lesson found" : "No previous lesson available")
                        .build()
        );
    }
}