package com.project.lms.modules.quiz.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.lms.modules.quiz.api.dto.AnswerResponse;
import com.project.lms.modules.quiz.domain.QuestionType;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;

/**
 * Response DTO for individual question answer in quiz attempt
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class QuizAttemptAnswerDetailResponse {
    Long questionId;
    QuestionType type;
    String questionText;
    Integer orderIndex;
    Double points;
    String explanation;
    
    // All available answers for this question
    List<AnswerResponse> answers;
    
    // Student's selected answer
    Long selectedAnswerId;
    String selectedAnswerText;
    
    // Grading information
    @JsonProperty("isCorrect")
    Boolean isCorrect;
    Double pointsEarned;
}
