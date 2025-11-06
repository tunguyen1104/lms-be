package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class UpdateQuestionOrderRequest {
    
    @NotNull(message = "Question IDs are required")
    private List<Long> questionIds;
}
