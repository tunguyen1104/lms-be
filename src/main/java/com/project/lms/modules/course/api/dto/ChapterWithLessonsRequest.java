package com.project.lms.modules.course.api.dto;


import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ChapterWithLessonsRequest {
    private Long id;
    @NotBlank(message = "Chapter title is required")
    @Size(min = 3, max = 200, message = "Chapter title must be between 3 and 200 characters")
    private String title;

    @Valid
    private List<LessonRequest> lessons;
    private Integer orderIndex;
}
