package com.project.lms.modules.quiz.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface QuizAttemptAnswerRepository extends JpaRepository<QuizAttemptAnswer, Long> {

    @Query("SELECT qaa FROM QuizAttemptAnswer qaa " +
            "LEFT JOIN FETCH qaa.question " +
            "LEFT JOIN FETCH qaa.selectedAnswer " +
            "WHERE qaa.attempt.id = :attemptId")
    List<QuizAttemptAnswer> findAllByAttemptIdWithDetails(@Param("attemptId") Long attemptId);

    @Modifying
    @Transactional
    void deleteByQuestionId(Long questionId);
}
