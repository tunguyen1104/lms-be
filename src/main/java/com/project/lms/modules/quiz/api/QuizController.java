package com.project.lms.modules.quiz.api;

import com.project.lms.modules.quiz.api.dto.QuizCreationRequest;
import com.project.lms.modules.quiz.application.QuizService;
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
}
