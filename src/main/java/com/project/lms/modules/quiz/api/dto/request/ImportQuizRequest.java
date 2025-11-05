package com.project.lms.modules.quiz.api.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
public class ImportQuizRequest {
    
    @NotNull(message = "Excel file is required")
    private MultipartFile file;
    
    @NotNull(message = "Course ID is required")
    private Long courseId;
    
    private Long lessonId; // Optional - if not provided, quiz will be course-level
}
