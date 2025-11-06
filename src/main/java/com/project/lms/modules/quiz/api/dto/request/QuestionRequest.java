package com.project.lms.modules.quiz.api.dto.request;

import com.project.lms.modules.quiz.domain.QuestionType;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class QuestionRequest {
    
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

    /**
     * Custom validation to ensure at least one correct answer exists
     */
    @AssertTrue(message = "Question must have at least one correct answer")
    public boolean isHasCorrectAnswer() {
        if (answers == null || answers.isEmpty() || answers.size() < 2) {
            return false;
        }
        long correctAnswersCount = answers.stream()
                .mapToLong(answer -> Boolean.TRUE.equals(answer.getIsCorrect()) ? 1 : 0)
                .sum();
        if (correctAnswersCount != 1) {
            throw new AppException(ErrorCode.QUESTION_MUST_HAVE_EXACTLY_ONE_CORRECT_ANSWER);
        }
        return true;
    }
}
