package com.project.lms.modules.quiz.api.dto.response;

import com.project.lms.modules.quiz.domain.QuizType;
import com.project.lms.modules.quiz.domain.ScoringMethod;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizResponse {
    private Long id;
    private String title;
    private String description;
    private QuizType quizType;
    private Long courseId;
    private Long lessonId;
    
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
    
    private Integer questionCount;
    private Double totalPoints;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
