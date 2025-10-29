package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Request DTO for submitting a quiz attempt
 */
@Getter
@Setter
public class SubmitQuizRequest {
    
    @NotNull(message = "Attempt ID is required")
    private Long attemptId;
    
    @NotEmpty(message = "Answers cannot be empty")
    @Valid
    private List<QuizAttemptAnswerRequest> answers;
}
