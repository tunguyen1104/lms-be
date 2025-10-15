package com.project.lms.modules.course.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChapterRepository extends JpaRepository<Chapter, Long> {

    boolean existsByTitleAndCourseId(String title, Long courseId);

    @Query("SELECT COALESCE(MAX(c.orderIndex), 0) + 1 FROM Chapter c WHERE c.course.id = :courseId")
    Integer findNextOrderIndexChapterByCourseId(@Param("courseId") Long courseId);
}