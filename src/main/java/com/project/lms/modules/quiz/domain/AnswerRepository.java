package com.project.lms.modules.quiz.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnswerRepository extends JpaRepository<Answer, Long> {

    /**
     * Find answers by IDs with question (avoid N+1 when validating)
     */
    @Query("""
            SELECT a FROM Answer a
            LEFT JOIN FETCH a.question
            WHERE a.id IN :ids
            """)
    List<Answer> findAllByIdWithQuestion(@Param("ids") List<Long> ids);
}
