package com.project.lms.modules.progress.domain;

import com.project.lms.modules.course.domain.Lesson;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entity to track learning progress for different types of learning content.
 * This design allows tracking progress for lessons, quizzes, assignments, etc.
 */
@Entity
@Table(name = "tbl_learning_progress",
        uniqueConstraints = @UniqueConstraint(columnNames = {"enrollment_id", "content_type", "content_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningProgress extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    /**
     * Type of content being tracked
     * Examples: LESSON, QUIZ, ASSIGNMENT, VIDEO, READING
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 50)
    private ContentType contentType;

    /**
     * ID of the content being tracked (polymorphic reference)
     * This could be lessonId, quizId, assignmentId, etc.
     */
    @Column(name = "content_id", nullable = false)
    private Long contentId;

    /**
     * Optional: Reference to the specific lesson if content_type is LESSON
     * This makes querying easier but is denormalized
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id")
    private Lesson lesson;

    /**
     * Progress status of this content
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProgressStatus status;

    /**
     * The score achieved for this specific content (e.g., 85.5).
     * Nullable because watching a Video usually doesn't generate a score.
     */
    @Column(name = "score")
    private Double score;

    /**
     * Percentage completion for this specific content (0-100)
     * For lessons: based on video watch time or reading completion
     * For quizzes: based on completion status
     */
    @Column(name = "completion_percentage", nullable = false)
    private float completionPercentage;

    /**
     * Time spent on this content in seconds
     */
    @Column(name = "time_spent_seconds")
    private Integer timeSpentSeconds;

    /**
     * When the user started this content
     */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /**
     * When the user completed this content
     */
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /**
     * Last time the user accessed this content
     */
    @Column(name = "last_accessed_at")
    private LocalDateTime lastAccessedAt;

    /**
     * Additional metadata in JSON format
     * Can store specific details like:
     * - Video watch positions
     * - Quiz answers
     * - Bookmarks
     * - Notes
     */
    @Column(columnDefinition = "TEXT")
    private String metadata;

    public void markAsCompleted() {
        this.status = ProgressStatus.COMPLETED;
        this.completionPercentage = 100;
        this.completedAt = LocalDateTime.now();
        this.lastAccessedAt = LocalDateTime.now();
    }

    public void updateProgress(float percentage) {
        this.completionPercentage = Math.min(100, Math.max(0, percentage));
        if (this.status == ProgressStatus.NOT_STARTED && percentage > 0) {
            this.status = ProgressStatus.IN_PROGRESS;
            this.startedAt = LocalDateTime.now();
        }
        if (percentage >= 100) {
            markAsCompleted();
        }
        this.lastAccessedAt = LocalDateTime.now();
    }
}
