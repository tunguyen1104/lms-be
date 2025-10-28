package com.project.lms.modules.quiz.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {

    @Query("SELECT DISTINCT q FROM Quiz q " +
           "LEFT JOIN FETCH q.questions qu " +
           "LEFT JOIN FETCH qu.answers " +
           "WHERE q.id = :id")
    Optional<Quiz> findByIdWithQuestionsAndAnswer(@Param("id") Long id);

    boolean existsByTitleIgnoreCase(String title);
}
