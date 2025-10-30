package com.project.lms.modules.quiz.api.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class QuizAnalyticsResponse {
    Long quizId;
    String quizTitle;
    
    // Overall statistics
    Integer totalAttempts;
    Integer completedAttempts;
    Integer totalStudentsAttempted;
    Integer studentsPassedCount;
    Integer studentsFailedCount;
    
    // Score analytics
    Double averageScore;
    Double highestScore;
    Double lowestScore;
    Double medianScore;
    Double standardDeviation;
    
    // Percentage analytics
    Double averagePercentage;
    Double passRate;
    
    // Time analytics
    Double averageCompletionTimeMinutes;
    Double fastestCompletionTimeMinutes;
    Double slowestCompletionTimeMinutes;
    
    // Difficulty analysis
    DifficultyLevel estimatedDifficulty; // Based on pass rate and avg score
    String difficultyReason;
    
    // Question analytics
    List<QuestionAnalyticsItem> questionAnalytics;
    
    // Most problematic questions
    List<QuestionAnalyticsItem> mostMissedQuestions;
    
    // Performance distribution
    PerformanceDistribution performanceDistribution;
    
    /**
     * Difficulty level enum
     */
    public enum DifficultyLevel {
        VERY_EASY,    // Pass rate > 90%
        EASY,         // Pass rate 75-90%
        MODERATE,     // Pass rate 50-75%
        HARD,         // Pass rate 25-50%
        VERY_HARD     // Pass rate < 25%
    }
    
    /**
     * Question analytics item
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class QuestionAnalyticsItem {
        Long questionId;
        String questionText;
        Integer totalAnswered;
        Integer correctCount;
        Integer incorrectCount;
        Double correctRate; // Percentage
        Double averageTimeSpentSeconds;
        Double difficultyScore; // 0-100, higher = harder
    }
    
    /**
     * Performance distribution
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class PerformanceDistribution {
        Integer excellent;      // 90-100%
        Integer good;           // 80-89%
        Integer satisfactory;   // 70-79%
        Integer needsImprovement; // 60-69%
        Integer poor;           // < 60%
    }
}
