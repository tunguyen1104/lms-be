package com.project.lms.modules.course.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeleteLessonRequest {
    @NotNull(message = "Lesson ID is required")
    private Long lessonId;

    @NotNull(message = "Chapter ID is required")
    private Long chapterId;
}
