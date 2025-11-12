package com.project.lms.modules.course.api.dto;

import com.project.lms.modules.course.domain.Lesson;
import jakarta.validation.constraints.*;
import lombok.*;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
public class LessonRequest implements Serializable {
    private Long id;

    @NotBlank(message = "Lesson title is required")
    @Size(min = 3, max = 200, message = "Lesson title must be between 3 and 200 characters")
    private String title;

    @NotNull(message = "Lesson type is required")
    private Lesson.Type type;

    private String content;

    @NotBlank(message = "Lesson description is required")
    private String description;

    @NotNull(message = "Lesson duration is required")
    @Min(value = 1, message = "Duration must be at least 1 minute")
    @Max(value = 600, message = "Duration cannot exceed 600 minutes")
    private int duration;

    @Size(max = 500, message = "Video URL cannot exceed 500 characters")
    private String videoUrl;

    private List<String> lessonMaterials;

    private Integer orderIndex;
}