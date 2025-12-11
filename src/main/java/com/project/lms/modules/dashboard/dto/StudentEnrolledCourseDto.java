package com.project.lms.modules.dashboard.dto;

import com.project.lms.modules.enrollment.domain.Enrollment;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class StudentEnrolledCourseDto {
    private Long enrollmentId;
    private Long courseId;
    private String title;
    private String thumbnailUrl;
    private String teacherName;
    private float progressPercentage;
    private boolean isCompleted;
    private LocalDateTime enrolledAt;
    private LocalDateTime completedAt;
    private Enrollment.Status status;
}
