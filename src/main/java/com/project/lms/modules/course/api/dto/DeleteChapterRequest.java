package com.project.lms.modules.course.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeleteChapterRequest {
    @NotNull(message = "Chapter ID is required")
    private Long chapterId;

    @NotNull(message = "Course ID is required")
    private Long courseId;
}
