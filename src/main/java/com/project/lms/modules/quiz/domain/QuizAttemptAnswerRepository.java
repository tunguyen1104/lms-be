package com.project.lms.modules.quiz.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface QuizAttemptAnswerRepository extends JpaRepository<QuizAttemptAnswer, Long> {
    
    @Query("SELECT qaa FROM QuizAttemptAnswer qaa " +
            "LEFT JOIN FETCH qaa.selectedAnswer " +
            "WHERE qaa.attempt.id = :attemptId AND qaa.question.id = :questionId")
    Optional<QuizAttemptAnswer> findByAttemptIdAndQuestionId(
            @Param("attemptId") Long attemptId,
            @Param("questionId") Long questionId
    );

    @Modifying
    @Transactional
    void deleteByQuestionId(Long questionId);
}
