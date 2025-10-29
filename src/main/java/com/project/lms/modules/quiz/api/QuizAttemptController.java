package com.project.lms.modules.quiz.api;

import com.project.lms.modules.quiz.api.dto.request.StartQuizRequest;
import com.project.lms.modules.quiz.api.dto.request.SubmitQuizRequest;
import com.project.lms.modules.quiz.api.dto.response.*;
import com.project.lms.modules.quiz.application.QuizAttemptService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
     */
    @PostMapping("/start")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Start a quiz", description = "Start a new quiz attempt or return existing in-progress attempt")
    public ApiResponse<StartQuizResponse> startQuiz(@Valid @RequestBody StartQuizRequest request) {
        StartQuizResponse response = quizAttemptService.startQuiz(request.getQuizId(), request.getEnrollmentId());
        return ApiResponse.<StartQuizResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Get current in-progress attempt
     * Student only
     */
    @GetMapping("/quiz/{quizId}/current")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get current attempt", description = "Get current in-progress attempt for a quiz")
    public ApiResponse<QuizAttemptResponse> getCurrentAttempt(
            @PathVariable Long quizId,
            @RequestParam Long enrollmentId
    ) {
        QuizAttemptResponse response = quizAttemptService.getCurrentAttempt(quizId, enrollmentId);
        return ApiResponse.<QuizAttemptResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .build();
    }

    /**
     * Get attempt history for a quiz
     * Student only - can view their own history
     */
    @GetMapping("/quiz/{quizId}/history")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get attempt history", description = "Get all attempts history for a quiz")
    public ApiResponse<List<QuizAttemptResponse>> getAttemptHistory(
            @PathVariable Long quizId,
            @RequestParam Long enrollmentId
    ) {
        List<QuizAttemptResponse> response = quizAttemptService.getAttemptHistory(quizId, enrollmentId);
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
     * Student only - can view their own highest score
     */
    @GetMapping("/quiz/{quizId}/highest-score")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get highest score", description = "Get highest score attempt for a quiz")
    public ApiResponse<QuizAttemptResponse> getHighestScore(
            @PathVariable Long quizId,
            @RequestParam Long enrollmentId
    ) {
        QuizAttemptResponse response = quizAttemptService.getHighestScore(quizId, enrollmentId);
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
}
