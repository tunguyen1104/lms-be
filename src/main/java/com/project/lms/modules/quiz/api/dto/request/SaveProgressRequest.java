package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaveProgressRequest {

    @NotEmpty(message = "Answers list cannot be empty")
    private List<AnswerProgress> answers;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AnswerProgress {
        
        @NotNull(message = "Question ID is required")
        private Long questionId;
        
        private Long selectedAnswerId; // null if not answered yet
    }
}
