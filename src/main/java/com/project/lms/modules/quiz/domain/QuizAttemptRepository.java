package com.project.lms.modules.quiz.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    /**
     * Find attempt with quiz and enrollment details (avoid N+1)
     */
    @Query("""
            SELECT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.course
            LEFT JOIN FETCH e.student
            WHERE qa.id = :attemptId
            """)
    Optional<QuizAttempt> findByIdWithDetails(@Param("attemptId") Long attemptId);

    /**
     * Find attempt with full details for review (avoid N+1)
     * Includes all attemptAnswers, questions, and answers
     */
    @Query("""
            SELECT DISTINCT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.student
            LEFT JOIN FETCH qa.attemptAnswers aa
            LEFT JOIN FETCH aa.question aq
            LEFT JOIN FETCH aq.answers
            LEFT JOIN FETCH aa.selectedAnswer
            WHERE qa.id = :attemptId
            """)
    Optional<QuizAttempt> findByIdWithFullDetailsForReview(@Param("attemptId") Long attemptId);

    /**
     * Find current in-progress attempt for student
     */
    @Query("""
            SELECT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.student
            WHERE qa.quiz.id = :quizId
            AND qa.enrollment.id = :enrollmentId
            AND qa.status = :status
            """)
    Optional<QuizAttempt> findByQuizAndEnrollmentAndStatus(
            @Param("quizId") Long quizId,
            @Param("enrollmentId") Long enrollmentId,
            @Param("status") AttemptStatus status
    );

    /**
     * Count attempts by quiz and enrollment
     */
    @Query("""
            SELECT COUNT(qa) FROM QuizAttempt qa
            WHERE qa.quiz.id = :quizId
            AND qa.enrollment.id = :enrollmentId
            """)
    Long countByQuizAndEnrollment(
            @Param("quizId") Long quizId,
            @Param("enrollmentId") Long enrollmentId
    );

    /**
     * Find all attempts by quiz and enrollment (with details)
     */
    @Query("""
            SELECT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.student
            WHERE qa.quiz.id = :quizId
            AND qa.enrollment.id = :enrollmentId
            ORDER BY qa.attemptNumber DESC
            """)
    List<QuizAttempt> findAllByQuizAndEnrollment(
            @Param("quizId") Long quizId,
            @Param("enrollmentId") Long enrollmentId
    );

    /**
     * Find highest score attempt
     */
    @Query("""
            SELECT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.student
            WHERE qa.quiz.id = :quizId
            AND qa.enrollment.id = :enrollmentId
            AND qa.status = 'COMPLETED'
            ORDER BY qa.score DESC
            LIMIT 1
            """)
    Optional<QuizAttempt> findHighestScoreAttempt(
            @Param("quizId") Long quizId,
            @Param("enrollmentId") Long enrollmentId
    );

    /**
     * Find max attempt number for quiz and enrollment
     */
    @Query("""
            SELECT COALESCE(MAX(qa.attemptNumber), 0)
            FROM QuizAttempt qa
            WHERE qa.quiz.id = :quizId
            AND qa.enrollment.id = :enrollmentId
            """)
    Integer findMaxAttemptNumber(
            @Param("quizId") Long quizId,
            @Param("enrollmentId") Long enrollmentId
    );

    /**
     * Find all attempts by course for statistics (Teacher/Admin)
     */
    @Query("""
            SELECT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.student s
            WHERE q.courseId = :courseId
            ORDER BY qa.submittedAt DESC
            """)
    List<QuizAttempt> findAllByCourseId(@Param("courseId") Long courseId);

    @Query("""
            SELECT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.student s
            WHERE q.courseId = :courseId
            AND s.id = :studentId
            ORDER BY qa.submittedAt DESC
            """)
    List<QuizAttempt> findAllByCourseIdAndStudentId(
            @Param("courseId") Long courseId,
            @Param("studentId") Long studentId
    );

    @Query("""
            SELECT DISTINCT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            LEFT JOIN FETCH qa.enrollment e
            LEFT JOIN FETCH e.student
            LEFT JOIN FETCH qa.attemptAnswers aa
            LEFT JOIN FETCH aa.question
            LEFT JOIN FETCH aa.selectedAnswer
            WHERE qa.quiz.id = :quizId
            ORDER BY qa.submittedAt DESC
            """)
    List<QuizAttempt> findAllByQuizIdWithDetails(@Param("quizId") Long quizId);

    @Query("""
            SELECT qa FROM QuizAttempt qa
            LEFT JOIN FETCH qa.quiz q
            WHERE qa.enrollment.id = :enrollmentId
            """)
    List<QuizAttempt> findByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    @Modifying
    @Transactional
    void deleteByQuizId(Long quizId);
}
