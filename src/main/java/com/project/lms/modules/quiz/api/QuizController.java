package com.project.lms.modules.quiz.api;

import com.project.lms.modules.quiz.api.dto.request.QuestionRequest;
import com.project.lms.modules.quiz.api.dto.request.QuestionUpdateRequest;
import com.project.lms.modules.quiz.api.dto.request.QuizCreationRequest;
import com.project.lms.modules.quiz.api.dto.request.QuizUpdateRequest;
import com.project.lms.modules.quiz.api.dto.request.UpdateQuestionOrderRequest;
import com.project.lms.modules.quiz.api.dto.request.ImportQuizRequest;
import com.project.lms.modules.quiz.application.QuizExcelService;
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
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/quizzes")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Quiz Management", description = "APIs for managing quizzes, questions and answers")
public class QuizController {
    QuizService quizService;
    QuizExcelService quizExcelService;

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

    @Operation(summary = "Get quizzes by Lesson ID", description = "Get all quizzes for a specific lesson")
    @GetMapping("/lesson/{lessonId}")
    public ResponseEntity<?> getQuizzesByLessonId(@PathVariable @NotNull Long lessonId) {
        log.info("Request to get quizzes by lesson: {}", lessonId);

        var quizResponse = quizService.getQuizByLessonId(lessonId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(quizResponse)
                        .message("Quizzes retrieved successfully")
                        .build()
        );
    }

    @Operation(
            summary = "Search quizzes with role-based filtering",
            description = "Search quizzes with dynamic filters. STUDENT: auto-filtered by enrolled courses and active quizzes only. TEACHER/ADMIN: can filter by all criteria including status."
    )
    @GetMapping("/search")
    public ResponseEntity<?> searchQuizzes(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) QuizType quizType,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        log.info("Request to search quizzes with filters");

        var quizPage = quizService.searchQuizzes(courseId, title, quizType, isActive, startDate, endDate, page, size);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(quizPage)
                        .message("Quizzes searched successfully")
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

    @Operation(summary = "Delete quiz", description = "Delete a quiz and all its questions/answers - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteQuiz(@PathVariable @NotNull Long id) {
        log.info("Request to delete quiz: {}", id);

        quizService.deleteQuiz(id);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Quiz deleted successfully")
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

    @Operation(summary = "Add question to quiz", description = "Add a new question with answers to an existing quiz - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping("/{quizId}/questions")
    public ResponseEntity<?> addQuestion(
            @PathVariable @NotNull Long quizId,
            @Valid @RequestBody QuestionRequest request) {
        log.info("Request to add question to quiz: {}", quizId);

        var questionResponse = quizService.addQuestion(quizId, request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(questionResponse)
                        .message("Question added successfully")
                        .build()
        );
    }

    @Operation(summary = "Update question", description = "Update a question and replace all its answers - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PutMapping("/{quizId}/questions/{questionId}")
    public ResponseEntity<?> updateQuestion(
            @PathVariable @NotNull Long quizId,
            @PathVariable @NotNull Long questionId,
            @Valid @RequestBody QuestionUpdateRequest request) {
        log.info("Request to update question {} in quiz {}", questionId, quizId);

        var questionResponse = quizService.updateQuestion(quizId, questionId, request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(questionResponse)
                        .message("Question updated successfully")
                        .build()
        );
    }

    @Operation(summary = "Delete question", description = "Delete a question from quiz - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @DeleteMapping("/{quizId}/questions/{questionId}")
    public ResponseEntity<?> deleteQuestion(
            @PathVariable @NotNull Long quizId,
            @PathVariable @NotNull Long questionId) {
        log.info("Request to delete question {} from quiz {}", questionId, quizId);

        quizService.deleteQuestion(quizId, questionId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Question deleted successfully")
                        .build()
        );
    }

    @Operation(summary = "Update question order", description = "Reorder questions in a quiz (drag and drop) - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PatchMapping("/{quizId}/questions/reorder")
    public ResponseEntity<?> updateQuestionOrder(
            @PathVariable @NotNull Long quizId,
            @Valid @RequestBody UpdateQuestionOrderRequest request) {
        log.info("Request to reorder questions in quiz: {}", quizId);

        quizService.updateQuestionOrder(quizId, request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message("Question order updated successfully")
                        .build()
        );
    }

    @Operation(summary = "Import quiz from Excel", description = "Import quiz with questions and answers from Excel file - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> importQuizFromExcel(@Valid @ModelAttribute ImportQuizRequest request) {
        log.info("Request to import quiz from Excel file: {}", request.getFile().getOriginalFilename());

        var importResponse = quizExcelService.importQuizFromExcel(request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(importResponse)
                        .message("Quiz imported successfully")
                        .build()
        );
    }

    @Operation(summary = "Export quiz results to Excel", description = "Export all quiz results for a course to Excel file - Admin/Teacher only")
    @PreAuthorize("hasRole('ADMIN') or hasRole('TEACHER')")
    @GetMapping("/course/{courseId}/export")
    public ResponseEntity<byte[]> exportQuizResultsToExcel(@PathVariable @NotNull Long courseId) {
        log.info("Request to export quiz results for course: {}", courseId);

        byte[] excelData = quizExcelService.exportQuizResultsToExcel(courseId);

        String filename = "quiz_results_course_" + courseId + "_" + 
                java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(excelData);
    }
}

