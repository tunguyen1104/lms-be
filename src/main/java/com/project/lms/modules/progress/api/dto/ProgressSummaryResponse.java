package com.project.lms.modules.progress.api.dto;

import lombok.*;

@Getter
@Setter
@Builder
public class ProgressSummaryResponse {
    
    private Long enrollmentId;
    
    // Overall metrics
    private float overallProgress; // 0-100
    private int totalItems;
    private int completedItems;
    private int inProgressItems;
    
    // Lesson-specific metrics
    private long totalLessons;
    private long completedLessons;
    
    // Status
    private Boolean isCompleted;
    private String status; // "Not Started", "In Progress", "Completed"
}
