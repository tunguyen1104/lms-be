package com.project.lms.modules.dashboard.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class StudentDashboardResponse {
    // The "Hero" section - usually the last accessed lesson
    private ResumeLearningDTO resumeLearning;

    // Overall stats
    private DashboardStatsDTO stats;

    // The list of courses for the grid view
    private List<EnrolledCourseDTO> courses;
}
