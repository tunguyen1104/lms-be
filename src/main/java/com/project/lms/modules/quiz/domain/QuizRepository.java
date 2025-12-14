package com.project.lms.modules.quiz.domain;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long>, JpaSpecificationExecutor<Quiz> {

    @Query("SELECT q FROM Quiz q " +
            "LEFT JOIN FETCH q.questions " +
            "WHERE q.id = :id")
    Optional<Quiz> findByIdWithQuestions(@Param("id") Long id);

    @Query("SELECT DISTINCT q FROM Quiz q " +
            "LEFT JOIN FETCH q.questions qu " +
            "LEFT JOIN FETCH qu.answers " +
            "WHERE q.id = :id")
    Optional<Quiz> findByIdWithQuestionsAndAnswer(@Param("id") Long id);

    @Query("SELECT q FROM Quiz q LEFT JOIN FETCH q.questions WHERE q.courseId = :courseId ORDER BY q.createdAt DESC")
    List<Quiz> findAllByCourseIdWithQuestions(@Param("courseId") Long courseId);

    boolean existsByTitleIgnoreCase(String title);

    @Query("SELECT q, c.title FROM Quiz q " +
            "JOIN Enrollment e ON e.course.id = q.courseId " +
            "JOIN e.course c " +
            "WHERE e.student.id = :studentId " +
            "AND e.status = 'APPROVED' " +
            "AND q.isActive = true " +
            "AND q.endTime IS NOT NULL " +
            "AND q.endTime > :now " +
            "AND NOT EXISTS (" +
            "    SELECT qa FROM QuizAttempt qa " +
            "    WHERE qa.quiz = q " +
            "    AND qa.enrollment = e " +
            "    AND (qa.isPassed = true OR (q.maxAttempts > 0 AND qa.attemptNumber >= q.maxAttempts))" +
            ") " +
            "ORDER BY q.endTime ASC")
    List<Object[]> findUpcomingQuizzesForStudent(@Param("studentId") Long studentId,
                                                 @Param("now") LocalDateTime now,
                                                 Pageable pageable);

    @Query("SELECT q FROM Quiz q WHERE q.lessonId = :lessonId ORDER BY q.createdAt DESC")
    List<Quiz> findByLessonId(@Param("lessonId") Long lessonId);

    @Query("SELECT q FROM Quiz q WHERE q.lessonId = :lessonId AND q.isActive = true ORDER BY q.createdAt DESC")
    List<Quiz> findByLessonIdAndIsActiveTrue(@Param("lessonId") Long lessonId);
}
