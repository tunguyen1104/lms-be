package com.project.lms.modules.course.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
public class CourseWithContentRequest implements Serializable {

    @Valid
    @NotNull(message = "Course information is required")
    private CourseCreationRequest course;

    @Valid
    private List<ChapterWithLessonsRequest> chapters;
}
