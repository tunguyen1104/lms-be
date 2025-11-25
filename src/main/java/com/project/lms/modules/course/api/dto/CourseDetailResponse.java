package com.project.lms.modules.course.api.dto;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CourseDetailResponse {
    Long id;
    String title;
    String description;
    String difficulty;
    String thumbnailUrl;
    BigDecimal price;
    Float rating;
    Long students;
    List<ChapterDetailResponse> chapters;
    InstructorResponse instructor;
}

