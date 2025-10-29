package com.project.lms.modules.quiz.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class QuizSubmitResultResponse {
    Long attemptId;
    Long quizId;
    String quizTitle;
    Integer attemptNumber;
    
    LocalDateTime startedAt;
    LocalDateTime completedAt;
    Integer durationMinutes;

    Double totalScore;
    Double score;
    Double percentage;
    @JsonProperty("isPassed")
    Boolean isPassed;
    
    Integer totalQuestions;
    Integer correctAnswers;
    Integer incorrectAnswers;
    Integer unansweredQuestions;
    
    // Additional info for student
    @JsonProperty("canRetake")
    Boolean canRetake;
    Integer remainingAttempts;
    String feedbackMessage;
}
