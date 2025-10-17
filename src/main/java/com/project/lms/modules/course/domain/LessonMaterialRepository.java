package com.project.lms.modules.course.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface LessonMaterialRepository extends JpaRepository<LessonMaterial, Long> {
    
    @Query("SELECT lm FROM LessonMaterial lm JOIN FETCH lm.file WHERE lm.lesson.id = :lessonId")
    List<LessonMaterial> findByLessonIdWithFile(@Param("lessonId") Long lessonId);

    @Query("SELECT lm FROM LessonMaterial lm JOIN FETCH lm.file WHERE lm.lesson.id = :lessonId AND lm.file.id = :fileId")
    Optional<LessonMaterial> findByLessonIdWithFileId(@Param("lessonId") Long lessonId, @Param("fileId") String fileId);

    @Modifying
    @Transactional
    @Query("DELETE FROM LessonMaterial lm WHERE lm.lesson.id = :lessonId")
    void deleteByLessonId(@Param("lessonId") Long lessonId);
}