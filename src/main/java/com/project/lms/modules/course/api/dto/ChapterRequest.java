package com.project.lms.modules.course.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
public class ChapterRequest {

    @NotBlank(message = "Chapter title is required")
    private String title;

    @NotNull(message = "Chapter title is required")
    private Long courseId;
}