package com.project.lms.modules.quiz.domain;

import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(
    name = "tbl_quiz_attempts",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_quiz_enrollment_attempt",
        columnNames = {"quiz_id", "enrollment_id", "attempt_number"}
    ),
    indexes = {
        @Index(name = "idx_attempt_quiz", columnList = "quiz_id"),
        @Index(name = "idx_attempt_enrollment", columnList = "enrollment_id"),
        @Index(name = "idx_attempt_status", columnList = "status"),
        @Index(name = "idx_attempt_submitted", columnList = "submitted_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"quiz", "enrollment", "attemptAnswers"})
public class QuizAttempt extends BaseEntity {

    @Column(name = "attempt_number", nullable = false)
    private Integer attemptNumber;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;// When the system finishes grading (may require review from teacher)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttemptStatus status;

    private Double score;
    private Double percentage;

    @Column(name = "is_passed")
    private Boolean isPassed;

    private Integer timeSpentSeconds;
    private LocalDateTime pausedAt;

    private String ipAddress;
    private String userAgent;

    @Column(name = "total_questions")
    private Integer totalQuestions;

    @Column(name = "correct_answers")
    private Integer correctAnswers;

    @Column(name = "incorrect_answers")
    private Integer incorrectAnswers;

    @Column(name = "unanswered_questions")
    private Integer unansweredQuestions;

    // Review status
    private Boolean isReviewed;
    private String teacherFeedback;
    private Long reviewedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<QuizAttemptAnswer> attemptAnswers;
}
