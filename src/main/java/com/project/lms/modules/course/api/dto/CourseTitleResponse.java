package com.project.lms.modules.course.api.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseTitleResponse {
    public Integer id;
    public String title;
}
