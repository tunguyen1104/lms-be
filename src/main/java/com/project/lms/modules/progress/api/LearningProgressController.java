package com.project.lms.modules.progress.api;

import com.project.lms.modules.progress.api.dto.ProgressUpdateRequest;
import com.project.lms.modules.progress.api.dto.ProgressSummaryResponse;
import com.project.lms.modules.progress.application.LearningProgressService;
import com.project.lms.modules.progress.domain.ContentType;
import com.project.lms.modules.progress.domain.LearningProgress;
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
@RequestMapping("/api/progress")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Learning Progress", description = "APIs for tracking learning progress")
public class LearningProgressController {

    LearningProgressService progressService;

    @PostMapping("/update")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Update learning progress", description = "Update progress for a specific content (lesson, quiz, etc.)")
    public ResponseEntity<ApiResponse<LearningProgress>> updateProgress(
            @Valid @RequestBody ProgressUpdateRequest request) {
        log.info("Request to update progress for enrollment: {}, content: {} {}",
                request.getEnrollmentId(), request.getContentType(), request.getContentId());

        LearningProgress progress = progressService.updateProgress(request);

        return ResponseEntity.ok(
                ApiResponse.<LearningProgress>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Progress updated successfully")
                        .data(progress)
                        .build()
        );
    }

    @PutMapping("/mark-completed")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Mark content as completed", description = "Mark a specific content (lesson, quiz, etc.) as completed")
    public ResponseEntity<ApiResponse<LearningProgress>> markAsCompleted(
            @Parameter(description = "Enrollment ID") @RequestParam Long enrollmentId,
            @Parameter(description = "Content type") @RequestParam ContentType contentType,
            @Parameter(description = "Content ID") @RequestParam Long contentId) {
        log.info("Request to mark as completed - enrollment: {}, content: {} {}",
                enrollmentId, contentType, contentId);

        progressService.markAsCompleted(enrollmentId, contentType, contentId);

        return ResponseEntity.ok(
                ApiResponse.<LearningProgress>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Content marked as completed")
                        .build()
        );
    }

    @GetMapping("/summary/{enrollmentId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    @Operation(summary = "Get progress summary", description = "Get comprehensive progress summary for an enrollment")
    public ResponseEntity<ApiResponse<ProgressSummaryResponse>> getProgressSummary(
            @Parameter(description = "Enrollment ID") @PathVariable Long enrollmentId) {
        log.info("Request to get progress summary for enrollment: {}", enrollmentId);

        ProgressSummaryResponse summary = progressService.getProgressSummary(enrollmentId);

        return ResponseEntity.ok(
                ApiResponse.<ProgressSummaryResponse>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(summary)
                        .build()
        );
    }

    @DeleteMapping("/enrollment/{enrollmentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @Operation(summary = "Delete all progress for an enrollment",
            description = "Delete all learning progress records associated with a specific enrollment (Admin/Teacher only)")
    public ResponseEntity<ApiResponse<String>> deleteProgressForEnrollment(
            @Parameter(description = "Enrollment ID") @PathVariable Long enrollmentId) {
        log.info("Request to delete all progress for enrollment: {}", enrollmentId);

        progressService.deleteProgressForEnrollment(enrollmentId);

        return ResponseEntity.ok(
                ApiResponse.<String>builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("All progress for enrollment deleted successfully")
                        .data("Enrollment ID: " + enrollmentId)
                        .build()
        );
    }
}
