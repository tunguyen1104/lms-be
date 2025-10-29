package com.project.lms.modules.quiz.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.lms.modules.quiz.domain.AttemptStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for Quiz Attempt Detail (full view with questions and answers)
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class QuizAttemptDetailResponse {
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
    
    // Detailed answers
    List<QuizAttemptAnswerDetailResponse> attemptAnswers;
}
