package com.project.lms.modules.course.api.dto;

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
