package com.project.lms.modules.quiz.api;
import com.project.lms.modules.quiz.api.dto.QuizCreationRequest;
import com.project.lms.modules.quiz.api.dto.QuizUpdateRequest;
import com.project.lms.modules.quiz.application.QuizService;
import com.project.lms.modules.quiz.domain.QuizType;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/quizzes")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Quiz Management", description = "APIs for managing quizzes, questions and answers")
public class QuizController {
    QuizService quizService;

    @Operation(summary = "Create new quiz", description = "Create a new quiz with questions and answers (Admin/Teacher only)")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping
    public ResponseEntity<?> createQuiz(@Valid @RequestBody QuizCreationRequest request) {
        log.info("Request to create quiz: {}", request.getTitle());

        var quizResponse = quizService.createQuiz(request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(quizResponse)
                        .message("Quiz created successfully")
                        .build()
        );
    }

    @Operation(summary = "Get quiz by ID", description = "Get quiz details. Students only see questions without correct answers marked")
    @GetMapping("/{id}")
    public ResponseEntity<?> getQuizById(@PathVariable @NotNull Long id) {
        log.info("Request to get quiz: {}", id);

        var quizResponse = quizService.getQuizById(id);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(quizResponse)
                        .message("Quiz retrieved successfully")
                        .build()
        );
    }

    @Operation(summary = "Get quizzes by course", description = "Get all quizzes for a specific course with pagination")
    @GetMapping("/course/{courseId}")
    public ResponseEntity<?> getQuizzesByCourse(
            @PathVariable @NotNull Long courseId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) QuizType quizType) {
        log.info("Request to get quizzes for course: {}", courseId);

        var quizPage = quizService.getQuizzesByCourse(courseId, page, size, quizType, title);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(quizPage)
                        .message("Quizzes retrieved successfully")
                        .build()
        );
    }

    @Operation(summary = "Get all quizzes by lesson ID", description = "Get all quizzes for a specific lesson")
    @GetMapping("/list/lesson/{lessonId}")
    public ResponseEntity<?> getAllQuizzesByLessonId(@PathVariable @NotNull Long lessonId) {
        log.info("Request to get all quizzes for lesson: {}", lessonId);

        var quizzes = quizService.getAllQuizzesByLessonId(lessonId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(quizzes)
                        .message("Quizzes retrieved successfully")
                        .build()
        );
    }

    @Operation(summary = "Update quiz metadata", description = "Update quiz basic information (title, description, settings, etc.) - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateQuiz(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody QuizUpdateRequest request) {
        log.info("Request to update quiz {}: {}", id, request.getTitle());

        var quizResponse = quizService.updateQuiz(id, request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(quizResponse)
                        .message("Quiz updated successfully")
                        .build()
        );
    }

    @Operation(summary = "Toggle quiz active status", description = "Activate or deactivate a quiz - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<?> toggleQuizStatus(@PathVariable @NotNull Long id) {
        log.info("Request to toggle status for quiz: {}", id);

        quizService.toggleQuizStatus(id);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Quiz status toggled successfully")
                        .build()
        );
    }
}
