package com.project.lms.modules.quiz.api;

import com.project.lms.modules.quiz.api.dto.response.CourseQuizStatisticsResponse;
import com.project.lms.modules.quiz.api.dto.response.QuizAnalyticsResponse;
import com.project.lms.modules.quiz.api.dto.response.StudentQuizHistoryResponse;
import com.project.lms.modules.quiz.api.dto.response.StudentQuizResultResponse;
import com.project.lms.modules.quiz.application.QuizStatisticsService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quiz-statistics")
@RequiredArgsConstructor
@Tag(name = "Quiz Statistics", description = "Quiz Statistics APIs for Teacher/Admin")
public class QuizStatisticsController {

    private final QuizStatisticsService quizStatisticsService;

    /**
     * Get course quiz statistics overview
     * Teacher/Admin only
     */
    @GetMapping("/course/{courseId}/overview")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(
            summary = "Get course quiz statistics",
            description = "Get comprehensive quiz statistics for a course including overall stats and per-quiz breakdown. Teacher can only view their own courses, Admin can view all."
    )
    public ApiResponse<CourseQuizStatisticsResponse> getCourseQuizStatistics(@PathVariable Long courseId) {
        CourseQuizStatisticsResponse response = quizStatisticsService.getCourseQuizStatistics(courseId);
        return ApiResponse.<CourseQuizStatisticsResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .message("Course quiz statistics retrieved successfully")
                .build();
    }

    /**
     * Get quiz results for all students in course
     * Teacher/Admin only
     */
    @GetMapping("/course/{courseId}/students-results")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(
            summary = "Get all students quiz results",
            description = "Get quiz results for all students in a course with detailed per-student and per-quiz breakdown. Teacher can only view their own courses, Admin can view all."
    )
    public ApiResponse<List<StudentQuizResultResponse>> getAllStudentQuizResults(@PathVariable Long courseId) {
        List<StudentQuizResultResponse> response = quizStatisticsService.getAllStudentQuizResults(courseId);
        return ApiResponse.<List<StudentQuizResultResponse>>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .message("Student quiz results retrieved successfully")
                .build();
    }

    /**
     * Get quiz history for a specific student in course
     * Teacher/Admin only
     */
    @GetMapping("/course/{courseId}/student/{studentId}/history")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(
            summary = "Get student quiz history",
            description = "Get detailed quiz attempt history for a specific student in a course. Teacher can only view their own courses, Admin can view all."
    )
    public ApiResponse<StudentQuizHistoryResponse> getStudentQuizHistory(@PathVariable Long courseId, @PathVariable Long studentId) {
        StudentQuizHistoryResponse response = quizStatisticsService.getStudentQuizHistory(courseId, studentId);
        return ApiResponse.<StudentQuizHistoryResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .message("Student quiz history retrieved successfully")
                .build();
    }

    @GetMapping("/quiz/{quizId}/analytics")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(
            summary = "Get quiz analytics",
            description = "Get comprehensive analytics for a quiz including difficulty analysis, most missed questions, average completion time, performance distribution, and per-question statistics. Teacher can only view their own courses, Admin can view all."
    )
    public ApiResponse<QuizAnalyticsResponse> getQuizAnalytics(@PathVariable Long quizId) {
        QuizAnalyticsResponse response = quizStatisticsService.getQuizAnalytics(quizId);
        return ApiResponse.<QuizAnalyticsResponse>builder()
                .data(response)
                .status(ApiResponse.Status.SUCCESS)
                .message("Quiz analytics retrieved successfully")
                .build();
    }
}
