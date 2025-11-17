package com.project.lms.modules.enrollment.api;

import com.project.lms.modules.enrollment.api.dto.*;
import com.project.lms.modules.enrollment.application.EnrollmentService;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/enrollments")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Enrollment", description = "APIs for managing course enrollments")
public class EnrollmentController {

    EnrollmentService enrollmentService;

    @Operation(summary = "Request enrollment in a course", description = "Submit an enrollment request for a course")
    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<?> requestEnrollment(@Valid @RequestBody EnrollmentRequest request) {
        log.info("Request to enroll student {} in course {}", request.getStudentId(), request.getCourseId());
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(enrollmentService.requestEnrollment(request))
                        .build()
        );
    }

    @DeleteMapping("/{enrollmentId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STUDENT')")
    @Operation(summary = "Cancel enrollment", description = "Cancel/delete an enrollment")
    public ResponseEntity<?> cancelEnrollment(
            @Parameter(description = "Enrollment ID") @PathVariable Long enrollmentId) {
        log.info("Cancelling enrollment: {}", enrollmentId);
        enrollmentService.cancelEnrollment(enrollmentId);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .build()
        );
    }

    @Operation(summary = "Get student enrollments")
    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<?> getMyEnrollments(
            @Parameter(description = "Filter by enrollment status (PENDING, APPROVED, REJECTED)") @RequestParam(required = false) Enrollment.Status status,
            @RequestParam(defaultValue = "1", required = false) int pageNumber,
            @RequestParam(defaultValue = "20", required = false) int pageSize) {
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(enrollmentService.getMyEnrollments(status, pageNumber, pageSize))
                        .build()
        );
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @Operation(
            summary = "Search students in a course with advanced filters",
            description = """
            Search and filter students enrolled in a specific course with advanced criteria.
            Only the teacher who owns the course can access this endpoint.
            
            **Search capabilities:**
            - Search by student's full name (case-insensitive, partial match)
            - Search by student's email (case-insensitive, partial match)
            - Filter by enrollment status (PENDING, APPROVED, REJECTED)
            
            **Use cases:**
            - Find specific student by name or email
            - Get all pending enrollment requests
            - List approved students
            - Review rejected enrollments
            
            **Returns:**
            - Paginated search results with student information
            - Course details
            - Enrollment status and timestamps
            - Sorted by most recent first
            """
    )
    public ResponseEntity<ApiResponse<Page<EnrollmentResponse>>> searchCourseStudentsForTeacher(
            @Parameter(description = "Course ID", required = true) @PathVariable Long courseId,
            @Parameter(description = "Search by student name or email") @RequestParam(required = false) String search,
            @Parameter(description = "Filter by enrollment status (PENDING, APPROVED, REJECTED)") @RequestParam(required = false) Enrollment.Status status,
            @Parameter(description = "Page number (starting from 1)") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Number of items per page") @RequestParam(defaultValue = "20") int size) {

        log.info("Teacher searching students for course {} - search: {}, status: {}, page: {}, size: {}",
                courseId, search, status, page, size);

        Page<EnrollmentResponse> enrollments = enrollmentService.searchCourseEnrollments(courseId, status, search, page, size);

        return ResponseEntity.ok(
                ApiResponse.<Page<EnrollmentResponse>>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(enrollments)
                        .message(String.format("Found %d student(s) matching criteria", enrollments.getTotalElements()))
                        .build()
        );
    }

    @PutMapping("/{enrollmentId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @Operation(summary = "Update enrollment status",
            description = "Approve or reject a pending enrollment request by updating its status")
    public ResponseEntity<?> updateEnrollmentStatus(
            @Parameter(description = "Enrollment ID") @PathVariable Long enrollmentId,
            @Parameter(description = "Status update request (APPROVED or REJECTED)")
            @Valid @RequestBody UpdateEnrollmentStatusRequest request) {
        log.info("Updating enrollment {} status to {}", enrollmentId, request.getStatus());
        String response = enrollmentService.updateEnrollmentStatus(enrollmentId, request);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message(response)
                        .build()
        );
    }
}