package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * Request DTO for starting a quiz attempt
 */
@Getter
@Setter
public class StartQuizRequest {
    
    @NotNull(message = "Quiz ID is required")
    private Long quizId;
    
    @NotNull(message = "Enrollment ID is required")
    private Long enrollmentId;
}
