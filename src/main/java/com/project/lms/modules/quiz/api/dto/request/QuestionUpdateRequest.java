package com.project.lms.modules.quiz.api.dto.request;

import com.project.lms.modules.quiz.domain.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class QuestionUpdateRequest {
    
    @NotBlank(message = "Question text is required")
    private String questionText;

    @NotNull(message = "Question type is required")
    private QuestionType type;

    @NotNull(message = "Points is required")
    @Positive(message = "Points must be positive")
    private Double points;
    
    private String explanation;
    
    @NotNull(message = "Answers are required")
    @Size(min = 2, message = "Question must have at least 2 answers")
    @Valid
    private List<AnswerRequest> answers;

    @AssertTrue(message = "Question must have at least one correct answer")
    public boolean isHasCorrectAnswer() {
        if (answers == null || answers.isEmpty()) {
            return false;
        }
        return answers.stream()
                .anyMatch(answer -> Boolean.TRUE.equals(answer.getIsCorrect()));
    }
}
