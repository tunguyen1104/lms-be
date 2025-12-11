package com.project.lms.modules.dashboard.api;

import com.project.lms.modules.dashboard.application.StudentDashboardService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
@Tag(name = "Dashboard", description = "APIs for dashboard data and statistics")
public class DashboardController {
    StudentDashboardService dashboardService;

    @GetMapping("/{studentId}")
    @PreAuthorize("hasRole('STUDENT') and #studentId == principal.id")
    public ResponseEntity<?> getStudentDashboard(@PathVariable Long studentId) {
        var dashboardData = dashboardService.getDashboard(studentId);
        return ResponseEntity.ok(ApiResponse.builder()
                .data(dashboardData)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }

    @GetMapping("/stats/{studentId}")
    @PreAuthorize("hasRole('STUDENT') and #studentId == principal.id")
    public ResponseEntity<?> getStudentStats(@PathVariable Long studentId) {
        var stats = dashboardService.getStudentStats(studentId);
        return ResponseEntity.ok(ApiResponse.builder()
                .data(stats)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }

    @GetMapping("/deadlines/{studentId}")
    @PreAuthorize("hasRole('STUDENT') and #studentId == principal.id")
    public ResponseEntity<?> getUpcomingCourses(@PathVariable Long studentId) {
        var deadlines = dashboardService.getUpcomingDeadlines(studentId);
        return ResponseEntity.ok(ApiResponse.builder()
                .data(deadlines)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }

    @GetMapping("/resume-learning/{studentId}")
    @PreAuthorize("hasRole('STUDENT') and #studentId == principal.id")
    public ResponseEntity<?> getResumeLearning(@PathVariable Long studentId) {
        var resumeLearning = dashboardService.getMostRecentActivity(studentId);
        return ResponseEntity.ok(ApiResponse.builder()
                .data(resumeLearning)
                .status(ApiResponse.Status.SUCCESS)
                .build());
    }
}
