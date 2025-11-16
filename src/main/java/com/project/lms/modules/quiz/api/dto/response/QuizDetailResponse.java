package com.project.lms.modules.quiz.api.dto.response;

import com.project.lms.modules.quiz.domain.QuizType;
import com.project.lms.modules.quiz.domain.ScoringMethod;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Detailed quiz response with all questions and answers
 * Used for ADMIN/TEACHER or STUDENT who is taking the quiz
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizDetailResponse {
    private Long id;
    private String title;
    private String description;
    private QuizType quizType;
    private Long courseId;
    private String courseName;
    private Long lessonId;
    private String lessonTitle;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer maxAttempts;
    private ScoringMethod scoringMethod;
    private Double passingPercentage;
    private Integer timeLimitMinutes;
    
    private Boolean isActive;
    private Boolean shuffleQuestions;
    private Boolean shuffleAnswers;
    private Boolean showResults;
    private Boolean showCorrectAnswers;
    
    private List<QuestionResponse> questions;
    
    private Integer questionCount;
    private Double totalPoints;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
