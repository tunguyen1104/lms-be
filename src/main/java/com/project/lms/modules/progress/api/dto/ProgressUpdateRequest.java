package com.project.lms.modules.progress.api.dto;

import com.project.lms.modules.progress.domain.ContentType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
public class ProgressUpdateRequest {
    
    @NotNull(message = "Enrollment ID is required")
    private Long enrollmentId;
    
    @NotNull(message = "Content type is required")
    private ContentType contentType;
    
    @NotNull(message = "Content ID is required")
    private Long contentId;
    
    @NotNull(message = "Completion percentage is required")
    @Min(value = 0, message = "Completion percentage must be between 0 and 100")
    @Max(value = 100, message = "Completion percentage must be between 0 and 100")
    private Float completionPercentage;
    
    private Integer timeSpentSeconds;
    
    private String metadata; // JSON string for additional data
}
