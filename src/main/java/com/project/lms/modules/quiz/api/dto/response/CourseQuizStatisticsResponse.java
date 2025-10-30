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
public class CourseQuizStatisticsResponse {
    Long courseId;
    String courseName;
    
    // Overall statistics
    Integer totalQuizzes;
    Integer activeQuizzes;
    Integer totalAttempts;
    Integer completedAttempts;
    
    // Student statistics
    Integer totalStudentsEnrolled;
    Integer studentsWithAttempts;
    
    // Score statistics
    Double averageScore;
    Double highestScore;
    Double lowestScore;
    Double averagePercentage;
    
    // Pass/Fail statistics
    Integer totalPassed;
    Integer totalFailed;
    Double passRate; // percentage
    
    // Quiz breakdown
    List<QuizStatisticItem> quizStatistics;
    
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class QuizStatisticItem {
        Long quizId;
        String quizTitle;
        Integer totalAttempts;
        Integer completedAttempts;
        Double averageScore;
        Double averagePercentage;
        Integer studentsAttempted;
        Integer studentsPassed;
        Integer studentsFailed;
        Double passRate;
    }
}
