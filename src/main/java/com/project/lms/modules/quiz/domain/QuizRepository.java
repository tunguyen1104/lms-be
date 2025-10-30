package com.project.lms.modules.quiz.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {

    @Query("SELECT q FROM Quiz q " +
            "LEFT JOIN FETCH q.questions " +
            "WHERE q.id = :id")
    Optional<Quiz> findByIdWithQuestions(@Param("id") Long id);

    @Query("SELECT DISTINCT q FROM Quiz q " +
            "LEFT JOIN FETCH q.questions qu " +
            "LEFT JOIN FETCH qu.answers " +
            "WHERE q.id = :id")
    Optional<Quiz> findByIdWithQuestionsAndAnswer(@Param("id") Long id);

    @Query(value = "SELECT q FROM Quiz q " +
            "WHERE q.courseId = :courseId " +
            "AND (:quizType IS NULL OR q.quizType = :quizType)" +
            "AND (:title IS NULL OR LOWER(q.title) LIKE LOWER(CONCAT('%', :title, '%')))",

            countQuery = "SELECT count(q) FROM Quiz q " +
                    "WHERE q.courseId = :courseId " +
                    "AND (:quizType IS NULL OR q.quizType = :quizType)" +
                    "AND (:title IS NULL OR LOWER(q.title) LIKE LOWER(CONCAT('%', :title, '%')))")
    @EntityGraph(attributePaths = "questions")
    Page<Quiz> findByCourseId(
            @Param("courseId") Long courseId,
            @Param("title") String title,
            @Param("quizType") QuizType quizType,
            Pageable pageable
    );

    @Query("SELECT q FROM Quiz q LEFT JOIN FETCH q.questions WHERE q.lessonId = :lessonId ORDER BY q.createdAt DESC")
    List<Quiz> findAllByLessonIdWithQuestions(@Param("lessonId") Long lessonId);

    @Query("SELECT q FROM Quiz q LEFT JOIN FETCH q.questions WHERE q.courseId = :courseId ORDER BY q.createdAt DESC")
    List<Quiz> findAllByCourseIdWithQuestions(@Param("courseId") Long courseId);

    boolean existsByTitleIgnoreCase(String title);
}
