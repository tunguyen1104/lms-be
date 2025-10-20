package com.project.lms.modules.progress.api;

import com.project.lms.modules.progress.api.dto.ProgressUpdateRequest;
import com.project.lms.modules.progress.application.LearningProgressService;
import com.project.lms.modules.progress.domain.LearningProgress;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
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
}
