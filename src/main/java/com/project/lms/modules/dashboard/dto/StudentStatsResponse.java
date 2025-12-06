package com.project.lms.modules.dashboard.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StudentStatsResponse {
    private Long activeCourses;
    private Long completedCourses;
    private Long totalCertificates;
    private Double averageScore;
    private Double totalLearningHours;
}
