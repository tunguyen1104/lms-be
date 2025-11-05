package com.project.lms.modules.quiz.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("SELECT q FROM Question q " +
            "LEFT JOIN FETCH q.answers " +
            "WHERE q.id = :id")
    Optional<Question> findByIdWithAnswers(@Param("id") Long id);

    @Query("SELECT DISTINCT q FROM Question q " +
            "LEFT JOIN FETCH q.quiz " +
            "WHERE q.id IN :questionIds")
    List<Question> findAllByIdWithQuiz(@Param("questionIds") List<Long> questionIds);

    @Query("SELECT COALESCE(MAX(q.orderIndex), 0) FROM Question q WHERE q.quiz.id = :quizId")
    Integer findMaxOrderIndexByQuizId(@Param("quizId") Long quizId);

    @Query("SELECT q FROM Question q WHERE q.quiz.id = :quizId AND q.orderIndex > :orderIndex ORDER BY q.orderIndex ASC")
    List<Question> findByQuizIdAndOrderIndexGreaterThan(@Param("quizId") Long quizId, @Param("orderIndex") Integer orderIndex);

    boolean existsByIdAndQuiz_Id(Long id, Long quizId);
}
