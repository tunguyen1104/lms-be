package com.project.lms.modules.quiz.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.lms.modules.quiz.domain.AttemptStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

/**
 * Response DTO for Quiz Attempt (summary view - for listing)
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class QuizAttemptResponse {
    Long id;
    Long quizId;
    String quizTitle;
    Long studentId;
    String studentName;
    Integer attemptNumber;
    
    LocalDateTime startedAt;
    LocalDateTime submittedAt;
    LocalDateTime completedAt;
    
    AttemptStatus status;
    
    Double score;
    Double percentage;
    @JsonProperty("isPassed")
    Boolean isPassed;
    
    Integer totalQuestions;
    Integer correctAnswers;
    Integer incorrectAnswers;
    Integer unansweredQuestions;
    
    Integer timeSpentSeconds;
    
    // Review information
    @JsonProperty("isReviewed")
    Boolean isReviewed;
    String teacherFeedback;
    Long reviewedBy;
    String reviewerName;
}
