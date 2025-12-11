package com.project.lms.modules.dashboard.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ResumeLearningDTO {
    private Long courseId;
    private String courseTitle;
    private String courseThumbnail;

    private Long lessonId;
    private String lessonTitle;
    private Long chapterId;
    private String chapterTitle;

    // To show "Resume at 45%" or similar
    private float progressPercentage;
    private LocalDateTime lastAccessedAt;
}
