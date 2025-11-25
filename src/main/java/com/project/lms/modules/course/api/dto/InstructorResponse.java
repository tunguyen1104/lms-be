package com.project.lms.modules.course.api.dto;

import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class InstructorResponse {
    String name;
    Integer courses;
    String bio;
    String avatarUrl;
}
