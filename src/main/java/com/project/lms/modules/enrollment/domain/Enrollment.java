package com.project.lms.modules.enrollment.domain;

import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.user.domain.User;
import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "tbl_enrollments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_enrollment_course_student",
                columnNames = {"course_id", "student_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Enrollment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private User student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    public enum Status {
        PENDING,
        APPROVED,
        REJECTED
    }

    /**
     * The final aggregated score for the course (0-100).
     */
    @Column(name = "final_score")
    private Double finalScore;

    // New field for completion tracking
    @Column(nullable = false)
    @Builder.Default
    private float progressPercentage = 0.0f;

    @Column(nullable = false)
    @Builder.Default
    private boolean isCompleted = false;

    private LocalDateTime completedAt;

    public void updateProgress(long completedCount, long totalCount) {
        if (totalCount == 0) {
            this.progressPercentage = 0;
            return;
        }

        this.progressPercentage = (float) completedCount / totalCount * 100;

        // Handle floating point inaccuracies (e.g., 99.999%)
        if (this.progressPercentage >= 99.9f) {
            this.progressPercentage = 100.0f;
            this.isCompleted = true;
            if (this.completedAt == null) {
                this.completedAt = LocalDateTime.now();
            }
        } else {
            this.isCompleted = false;
            this.completedAt = null; // Reset if new content was added
        }
    }
}