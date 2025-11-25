package com.project.lms.modules.course.api.dto;

import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Data
@Builder
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class ChapterDetailResponse {
    String title;
    Integer lectures;
    Long durationInMinutes;
    List<LessonPreview> lessons;
}
