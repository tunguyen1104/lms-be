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

    @DeleteMapping("/{courseId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STUDENT')")
    @Operation(summary = "Cancel enrollment", description = "Cancel/delete an enrollment")
    public ResponseEntity<?> cancelEnrollment(
            @Parameter(description = "Enrollment ID") @PathVariable Long courseId) {
        log.info("Cancelling enrollment: {}", courseId);
        enrollmentService.cancelEnrollment(courseId);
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
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @Operation(
            summary = "Search students/enrollments (Filter by Course optional)",
            description = """
        Search and filter enrollments.
        - If **courseId** is provided: Search within that specific course.
        - If **courseId** is missing: Search across ALL courses owned by the teacher.
        """
    )
    public ResponseEntity<ApiResponse<Page<EnrollmentResponse>>> searchCourseStudentsForTeacher(
            @Parameter(description = "Course ID (Optional. If empty, search all courses)")
            @RequestParam(required = false) Long courseId,

            @Parameter(description = "Search by student name or email")
            @RequestParam(required = false) String search,

            @Parameter(description = "Filter by enrollment status")
            @RequestParam(required = false) Enrollment.Status status,

            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.info("Searching enrollments - courseId: {}, search: {}, status: {}", courseId, search, status);

        Page<EnrollmentResponse> enrollments = enrollmentService.searchCourseEnrollments(courseId, status, search, page, size);

        return ResponseEntity.ok(
                ApiResponse.<Page<EnrollmentResponse>>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(enrollments)
                        .message(String.format("Found %d enrollment(s)", enrollments.getTotalElements()))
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