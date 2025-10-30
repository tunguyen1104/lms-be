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
public class StudentQuizHistoryResponse {
    Long studentId;
    String studentName;
    String studentEmail;
    Long courseId;
    String courseName;
    
    // Student statistics
    Integer totalAttempts;
    Integer completedAttempts;
    Integer passedAttempts;
    Integer failedAttempts;
    
    Double averageScore;
    Double averagePercentage;
    Double highestScore;
    Double lowestScore;
    
    // All attempts
    List<QuizAttemptResponse> attempts;
}
