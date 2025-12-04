package com.project.lms.modules.quiz.domain;

import com.project.lms.shared.domain.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(
        name = "tbl_quizzes",
        indexes = {
                @Index(name = "idx_quiz_course", columnList = "course_id"),
                @Index(name = "idx_quiz_lesson", columnList = "lesson_id"),
                @Index(name = "idx_quiz_active", columnList = "is_active"),
                @Index(name = "idx_quiz_time", columnList = "start_time, end_time"),
                @Index(name = "idx_quiz_type", columnList = "quiz_type")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Quiz extends BaseEntity {

    @Column(nullable = false)
    private String title;

    @Lob
    private String description;

    /**
     * Type of quiz: LESSON_QUIZ, COURSE_QUIZ
     * Determines the scope and behavior of the quiz
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "quiz_type", nullable = false)
    private QuizType quizType;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "lesson_id")
    private Long lessonId;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    /**
     * Note: -1 = unlimited.
     */
    private Integer maxAttempts;

    @Enumerated(EnumType.STRING)
    private ScoringMethod scoringMethod;

    private Double passingPercentage;

    private Integer timeLimitMinutes;

    @Column(nullable = false)
    private Boolean isActive;

    @Column(nullable = false)
    private Boolean shuffleQuestions;

    @Column(nullable = false)
    private Boolean shuffleAnswers;

    @Column(nullable = false)
    private Boolean showResults;

    @Column(nullable = false)
    private Boolean showCorrectAnswers;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private Set<Question> questions;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<QuizAttempt> attempts;
}
