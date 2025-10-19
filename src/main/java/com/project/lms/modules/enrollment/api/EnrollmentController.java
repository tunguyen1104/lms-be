package com.project.lms.modules.enrollment.api;

import com.project.lms.modules.enrollment.api.dto.*;
import com.project.lms.modules.enrollment.application.EnrollmentService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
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
    @PreAuthorize("hasRole('ADMIN') or hasRole('STUDENT') or hasRole('TEACHER')")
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
}