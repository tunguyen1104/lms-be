package com.project.lms.modules.quiz.api;

import com.project.lms.modules.quiz.api.dto.response.QuizResponse;
import com.project.lms.modules.quiz.api.dto.request.ReviewQuizAttemptRequest;
import com.project.lms.modules.quiz.api.dto.request.SaveProgressRequest;
import com.project.lms.modules.quiz.api.dto.request.SubmitQuizRequest;
import com.project.lms.modules.quiz.api.dto.response.*;
import com.project.lms.modules.quiz.application.QuizAttemptService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quiz-attempts")
@RequiredArgsConstructor
@Tag(name = "Quiz Attempt", description = "Quiz Attempt Management APIs")
public class QuizAttemptController {

    private final QuizAttemptService quizAttemptService;

    /**
     * Start a new quiz attempt
     * Student only - can start quiz they are enrolled in
     * enrollmentId is optional and will be auto-resolved from authenticated user if not provided
     */
    @PostMapping("/quiz/{quizId}/start")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Start a quiz", description = "Start a new quiz attempt or return existing in-progress attempt. enrollmentId is optional.")
    public ApiResponse<StartQuizResponse> startQuiz(@NotNull @PathVariable Long quizId) {
        StartQuizResponse response = quizAttemptService.startQuiz(quizId);
        return ApiResponse.<StartQuizResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Get current in-progress attempt
     * Student only - automatically resolves enrollment from authenticated user
     */
    @GetMapping("/quiz/{quizId}/current")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get current attempt", description = "Get current in-progress attempt for a quiz (auto-resolves enrollment)")
    public ApiResponse<QuizAttemptResponse> getCurrentAttempt(@PathVariable Long quizId) {
        QuizAttemptResponse response = quizAttemptService.getCurrentAttempt(quizId);
        return ApiResponse.<QuizAttemptResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Get attempt history for a quiz
     * Student only - can view their own history (auto-resolves enrollment)
     */
    @GetMapping("/quiz/{quizId}/history")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get attempt history", description = "Get all attempts history for a quiz (auto-resolves enrollment)")
    public ApiResponse<List<QuizAttemptResponse>> getAttemptHistory(@PathVariable Long quizId) {
        List<QuizAttemptResponse> response = quizAttemptService.getAttemptHistory(quizId);
        return ApiResponse.<List<QuizAttemptResponse>>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Submit quiz attempt
     * Student only
     */
    @PostMapping("/submit")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Submit quiz", description = "Submit quiz answers and get result")
    public ApiResponse<QuizSubmitResultResponse> submitQuiz(
            @Valid @RequestBody SubmitQuizRequest request
    ) {
        QuizSubmitResultResponse response = quizAttemptService.submitQuiz(request);
        return ApiResponse.<QuizSubmitResultResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Get highest score for a quiz
     * Student only - can view their own highest score (auto-resolves enrollment)
     */
    @GetMapping("/quiz/{quizId}/highest-score")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get highest score", description = "Get highest score attempt for a quiz (auto-resolves enrollment)")
    public ApiResponse<QuizAttemptResponse> getHighestScore(@PathVariable Long quizId) {
        QuizAttemptResponse response = quizAttemptService.getHighestScore(quizId);
        return ApiResponse.<QuizAttemptResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Get attempt detail (for review)
     * Student can view their own attempts
     * Teacher/Admin can view all attempts
     */
    @GetMapping("/{attemptId}/detail")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    @Operation(summary = "Get attempt detail", description = "Get detailed attempt with all questions and answers")
    public ApiResponse<QuizAttemptDetailResponse> getAttemptDetail(
            @PathVariable Long attemptId
    ) {
        QuizAttemptDetailResponse response = quizAttemptService.getAttemptDetail(attemptId);
        return ApiResponse.<QuizAttemptDetailResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Save quiz progress (auto-save)
     * Student only - save draft answers without submitting
     */
    @PostMapping("/{attemptId}/save-progress")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Save quiz progress", description = "Auto-save draft answers without submitting")
    public ApiResponse<Void> saveQuizProgress(
            @PathVariable Long attemptId,
            @Valid @RequestBody SaveProgressRequest request
    ) {
        quizAttemptService.saveQuizProgress(attemptId, request);
        return ApiResponse.<Void>builder()
                .status(ApiResponse.Status.SUCCESS)
                .message("Progress saved successfully")
                .build();
    }

    /**
     * Get all attempts for a quiz (Teacher/Admin)
     * Shows detailed information for all student attempts
     */
    @GetMapping("/quiz/{quizId}/all-attempts")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Get all quiz attempts", description = "Get all attempts for a quiz with full details (Teacher/Admin only)")
    public ApiResponse<List<QuizAttemptDetailResponse>> getAllAttemptsForQuiz(@PathVariable Long quizId) {
        List<QuizAttemptDetailResponse> response = quizAttemptService.getAllAttemptsForQuiz(quizId);
        return ApiResponse.<List<QuizAttemptDetailResponse>>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Get available quizzes for student in a course
     * Student only - returns only quizzes that have NOT been completed yet
     */
    @GetMapping("/course/{courseId}/available")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get available quizzes", description = "Get quizzes in a course that student has not completed yet (no COMPLETED attempts)")
    public ApiResponse<List<QuizResponse>> getAvailableQuizzes(@PathVariable Long courseId) {
        List<QuizResponse> response = quizAttemptService.getAvailableQuizzes(courseId);
        return ApiResponse.<List<QuizResponse>>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Review and grade quiz attempt
     * Teacher/Admin only - can provide feedback and adjust score
     */
    @PatchMapping("/{attemptId}/review")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(
            summary = "Review and grade quiz attempt",
            description = "Teacher/Admin can review quiz attempt, provide feedback and optionally adjust the score. Teacher can only review their own course's quizzes."
    )
    public ApiResponse<Void> reviewQuizAttempt(@PathVariable Long attemptId, @Valid @RequestBody ReviewQuizAttemptRequest request) {
        quizAttemptService.reviewQuizAttempt(attemptId, request);
        return ApiResponse.<Void>builder()
                .status(ApiResponse.Status.SUCCESS)
                .message("Quiz attempt reviewed successfully")
                .build();
    }
}
