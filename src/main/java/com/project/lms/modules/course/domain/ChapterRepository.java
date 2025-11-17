package com.project.lms.modules.course.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChapterRepository extends JpaRepository<Chapter, Long> {

    boolean existsByTitleAndCourse_Id(String title, Long courseId);

    @Query("SELECT COALESCE(MAX(c.orderIndex), 0) + 1 FROM Chapter c WHERE c.course.id = :courseId")
    Integer findNextOrderIndexChapterByCourseId(@Param("courseId") Long courseId);
    
    @Query("SELECT c FROM Chapter c LEFT JOIN FETCH c.lessons WHERE c.course.id = :courseId AND c.orderIndex > :orderIndex ORDER BY c.orderIndex ASC")
    List<Chapter> findByCourseIdAndOrderIndexGreaterThanOrderByOrderIndexAsc(@Param("courseId") Long courseId, @Param("orderIndex") Integer orderIndex);

    @Query("SELECT c FROM Chapter c LEFT JOIN FETCH c.lessons WHERE c.course.id = :courseId AND c.orderIndex < :orderIndex ORDER BY c.orderIndex DESC")
    List<Chapter> findByCourseIdAndOrderIndexLessThanOrderByOrderIndexDesc(@Param("courseId") Long courseId, @Param("orderIndex") Integer orderIndex);

    @Query("SELECT DISTINCT c FROM Chapter c JOIN FETCH c.course WHERE c.id IN :ids")
    List<Chapter> findAllByIdWithCourse(@Param("ids") Collection<Long> ids);

    @Query("SELECT DISTINCT c FROM Chapter c LEFT JOIN FETCH c.lessons WHERE c.course.id = :courseId")
    List<Chapter> findAllByCourseIdWithLessons(@Param("courseId") Long courseId);

    @Query("SELECT c FROM Chapter c LEFT JOIN FETCH c.lessons WHERE c.id = :id")
    Optional<Chapter> findByIdWithLessons(@Param("id") Long id);

    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Chapter c WHERE c.course.id = :courseId AND c.id != :id AND LOWER(c.title) = LOWER(:title)")
    boolean existsByTitleInCourse(@Param("courseId") Long courseId, @Param("title") String title, @Param("id") Long id);

    @Query("SELECT COALESCE(MAX(c.orderIndex), 0) FROM Chapter c WHERE c.course.id = :courseId")
    int getNextOrderIndexByChapter(@Param("courseId") Long courseId);

    boolean existsByTitleAndCourseId(String title, Long courseId);

    @Query("SELECT c FROM Chapter c LEFT JOIN FETCH c.lessons WHERE c.course.id = :courseId ORDER BY c.orderIndex ASC")
    List<Chapter> findAllByCourseIdWithLessonsOrderByOrderIndexAsc(@Param("courseId") Long courseId);
}
