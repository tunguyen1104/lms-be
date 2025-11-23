package com.project.lms.modules.course.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CurriculumRequest {
    @NotNull(message = "Chapters list cannot be null")
    private List<ChapterWithLessonsRequest> chapters;
}
