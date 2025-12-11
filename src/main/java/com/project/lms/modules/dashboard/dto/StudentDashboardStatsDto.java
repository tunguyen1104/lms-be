package com.project.lms.modules.dashboard.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class StudentDashboardStatsDto {
    private long totalCourses;
    private long completedCourses;
    private long inProgressCourses;
}
