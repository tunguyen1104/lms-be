package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AnswerRequest {
    
    @NotBlank(message = "Answer text is required")
    private String answerText;
    
    @NotNull(message = "isCorrect field is required")
    private Boolean isCorrect;
}
