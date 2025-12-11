package com.project.lms.modules.dashboard.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UpcomingDeadlineDTO {
    private Long id;                // Quiz ID or Assignment ID
    private String title;           // "Midterm Exam"
    private String courseTitle;     // "Advanced Java"
    private LocalDateTime deadline; // The specific due date
    private String type;            // "QUIZ", "ASSIGNMENT"
    private Integer timeLimitMinutes;

    // Helper for frontend to show "Due in 2 days"
    private long daysRemaining;

    // Status context
    private boolean isOverdue;
}