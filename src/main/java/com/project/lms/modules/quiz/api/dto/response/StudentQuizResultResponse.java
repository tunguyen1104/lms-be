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
public class StudentQuizResultResponse {
    Long studentId;
    String studentName;
    String studentEmail;
    
    // Overall statistics for this student
    Integer totalQuizzes;
    Integer quizzesAttempted;
    Integer quizzesCompleted;
    Integer quizzesPassed;
    Integer quizzesFailed;
    
    Double averageScore;
    Double averagePercentage;
    Double overallPassRate;
    
    // Individual quiz results
    List<QuizResultItem> quizResults;
    
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class QuizResultItem {
        Long quizId;
        String quizTitle;
        Integer totalAttempts;
        Integer bestAttemptNumber;
        Double bestScore;
        Double bestPercentage;
        Boolean isPassed;
        Double averageScore;
        Double averagePercentage;
    }
}
