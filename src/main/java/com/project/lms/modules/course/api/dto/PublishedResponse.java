package com.project.lms.modules.course.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.project.lms.modules.course.domain.CourseStatus;
import lombok.*;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublishedResponse {
    private Long courseId;
    private CourseStatus courseStatus;
    private String message;
    private Boolean status;
}
