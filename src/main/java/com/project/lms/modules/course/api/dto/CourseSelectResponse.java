package com.project.lms.modules.course.api.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class CourseSelectResponse {
    private Long id;
    private String title;
}