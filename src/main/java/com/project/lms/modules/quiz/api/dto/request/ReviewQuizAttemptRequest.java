package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewQuizAttemptRequest {

    @NotBlank(message = "Teacher feedback is required")
    private String teacherFeedback;

    private Double adjustedScore;

    @NotNull(message = "isReviewed is required")
    private Boolean isReviewed = true;
}
