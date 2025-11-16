package com.project.lms.modules.quiz.api.dto.request;

import com.project.lms.modules.quiz.domain.ScoringMethod;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Update quiz metadata only (no questions)
 */
@Getter
@Setter
public class QuizUpdateRequest {
    
    @NotBlank(message = "Quiz title is required")
    @Size(min = 3, max = 200, message = "Quiz title must be between 3 and 200 characters")
    private String title;
    
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private Boolean isActive;
    
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @NotNull(message = "Time limit cannot be null")
    @Min(value = 1, message = "Time limit must be at least 1 minute")
    private Integer timeLimitMinutes;

    @NotNull(message = "Max attempts cannot be null")
    @Min(value = -1, message = "Max attempts must be -1 (unlimited) or greater than 0")
    private Integer maxAttempts;

    @NotNull(message = "Passing Percentage cannot be null")
    @DecimalMin(value = "0.0", message = "Passing Percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "Passing Percentage must not exceed 100")
    private Double passingPercentage;
    
    @NotNull(message = "Scoring method is required")
    private ScoringMethod scoringMethod;
    
    @NotNull(message = "shuffleQuestions flag is required")
    private Boolean shuffleQuestions;
    
    @NotNull(message = "shuffleAnswers flag is required")
    private Boolean shuffleAnswers;
    
    @NotNull(message = "showResults flag is required")
    private Boolean showResults;
    
    @NotNull(message = "showCorrectAnswers flag is required")
    private Boolean showCorrectAnswers;

    /**
     * Custom validation for time range
     */
    @AssertTrue(message = "End time must be after start time")
    public boolean isValidTimeRange() {
        if (startTime != null && endTime != null) {
            return endTime.isAfter(startTime);
        }
        return true;
    }
}
