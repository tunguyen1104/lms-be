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
    @PreAuthorize("hasAnyRole('STUDENT')")
    public ResponseEntity<?> getMyEnrollments(
            @RequestParam(defaultValue = "1", required = false) int pageNumber,
            @RequestParam(defaultValue = "20", required = false) int pageSize) {
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(enrollmentService.getMyEnrollments(pageNumber, pageSize))
                        .build()
        );
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Get course enrollments for teacher", description = "Retrieve all enrollments for a specific course with optional filters")
    public ResponseEntity<?> getCourseEnrollmentsForTeacher(
            @Parameter(description = "Course ID") @PathVariable Long courseId,
            @Parameter(description = "Filter by status") @RequestParam(required = false) Enrollment.Status status,
            @Parameter(description = "Page number (1-based)") @RequestParam(defaultValue = "1", required = false) int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20", required = false) int size) {
        log.info("Retrieving enrollments for course: {} with status: {}", courseId, status);
        Page<EnrollmentResponse> response = enrollmentService.getCourseEnrollmentsForTeacher(courseId, status, page, size);
        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(response)
                        .build()
        );
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all enrollments for admin",
            description = "Retrieve all enrollments with multiple filter options: status, course, student name/email")
    public ResponseEntity<?> getAllEnrollmentsForAdmin(
            @Parameter(description = "Filter by enrollment status") @RequestParam(required = false) Enrollment.Status status,
            @Parameter(description = "Filter by course ID") @RequestParam(required = false) Long courseId,
            @Parameter(description = "Filter by student name or email (partial match)") @RequestParam(required = false) String studentName,
            @Parameter(description = "Page number (1-based)") @RequestParam(defaultValue = "1", required = false) int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20", required = false) int size) {

        log.info("Admin retrieving enrollments - Status: {}, CourseId: {}, StudentName: {}",
                status, courseId, studentName);

        Page<EnrollmentResponse> response = enrollmentService.getAllEnrollmentsForAdmin(
                status, courseId, studentName, page, size);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(response)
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