package com.project.lms.modules.quiz.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.lms.modules.quiz.api.dto.QuestionResponse;
import com.project.lms.modules.quiz.domain.AttemptStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO when starting a quiz attempt
 * Contains quiz info and questions for the student to answer
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StartQuizResponse {
    // Attempt information
    Long attemptId;
    Integer attemptNumber;
    AttemptStatus status;
    LocalDateTime startedAt;
    
    // Quiz information
    Long quizId;
    String quizTitle;
    String description;
    Integer timeLimitMinutes;
    LocalDateTime endTime; // Quiz availability end time
    
    @JsonProperty("shuffleQuestions")
    Boolean shuffleQuestions;
    
    @JsonProperty("shuffleAnswers")
    Boolean shuffleAnswers;
    
    Integer totalQuestions;
    Double totalPoints;
    Double passingPercentage;
    
    // Questions to answer
    List<QuestionResponse> questions;
    
    // Instructions
    @JsonProperty("showResults")
    Boolean showResults;
    
    @JsonProperty("showCorrectAnswers")
    Boolean showCorrectAnswers;
}
