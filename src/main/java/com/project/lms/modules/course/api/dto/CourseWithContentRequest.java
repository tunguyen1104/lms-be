package com.project.lms.modules.course.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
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

    @Getter
    @Setter
    public static class ChapterWithLessonsRequest implements Serializable {
        
        @NotBlank(message = "Chapter title is required")
        @Size(min = 3, max = 200, message = "Chapter title must be between 3 and 200 characters")
        private String title;

        @Valid
        private List<LessonRequest> lessons;
    }
}
