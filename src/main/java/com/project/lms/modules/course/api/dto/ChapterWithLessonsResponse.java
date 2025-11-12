package com.project.lms.modules.course.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ChapterWithLessonsResponse {
    private Long id;
    private String title;
    private List<LessonResponse> lessons;
    private Integer orderIndex;
}
