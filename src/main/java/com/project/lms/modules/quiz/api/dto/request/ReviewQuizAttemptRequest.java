package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewQuizAttemptRequest {

    @NotBlank(message = "Teacher feedback is required")
    private String teacherFeedback;

    @DecimalMin(value = "0.0", message = "Adjusted score must be at least 0")
    @DecimalMax(value = "999999.99", message = "Adjusted score is too large")
    private Double adjustedScore;

    @NotNull(message = "isReviewed is required")
    private Boolean isReviewed = true;
}
