package com.project.lms.modules.course.domain;

import com.project.lms.modules.course.api.dto.LessonRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {

    @Query("SELECT l FROM Lesson l LEFT JOIN FETCH l.chapter WHERE l.id = :id")
    Optional<Lesson> findByIdWithChapters(@Param("id") Long id);

    @Query("SELECT CASE WHEN COUNT(l) > 0 THEN true ELSE false END " +
            "FROM Lesson l JOIN l.chapter c WHERE l.id = :lessonId AND c.course.id = :courseId")
    Boolean existsByIdAndCourseId(@Param("lessonId") Long lessonId, @Param("courseId") Long courseId);
    
    boolean existsByTitleAndChapter_Id(String title, Long chapterId);

    @Query("SELECT COALESCE(MAX(l.orderIndex), 0) + 1 FROM Lesson l WHERE l.chapter.id = :chapterId")
    Integer getNextOrderIndexLessonByChapter(@Param("chapterId") Long chapterId);

    @Query("SELECT CASE WHEN COUNT(l) > 0 THEN true ELSE false END FROM Lesson l WHERE l.chapter.id = :chapterId AND l.id != :id AND LOWER(l.title) = LOWER(:title)")
    boolean existsByTitleInChapter(@Param("chapterId") Long chapterId, @Param("title") String title, @Param("id") Long id);

    @Query("SELECT COUNT(l) FROM Lesson l WHERE l.chapter.id = :chapterId")
    long countByChapterId(@Param("chapterId") Long chapterId);
    
    @Query("SELECT l FROM Lesson l WHERE l.chapter.id = :chapterId AND l.orderIndex > :orderIndex ORDER BY l.orderIndex ASC")
    List<Lesson> findByChapterIdAndOrderIndexGreaterThanOrderByOrderIndexAsc(@Param("chapterId") Long chapterId, @Param("orderIndex") Integer orderIndex);

    @Query("SELECT l FROM Lesson l JOIN l.chapter c WHERE c.course.id = :courseId")
    List<Lesson> findAllByCourseId(@Param("courseId") Long courseId);

    @Query("SELECT l FROM Lesson l WHERE l.chapter.id = :chapterId AND l.orderIndex < :orderIndex ORDER BY l.orderIndex DESC")
    List<Lesson> findByChapterIdAndOrderIndexLessThanOrderByOrderIndexDesc(@Param("chapterId") Long chapterId, @Param("orderIndex") Integer orderIndex);

    @Query("SELECT DISTINCT l FROM Lesson l JOIN FETCH l.chapter WHERE l.id IN :ids")
    List<Lesson> findAllByIdWithChapter(@Param("ids") Collection<Long> ids);

    @Query("SELECT distinct l from Lesson l LEFT JOIN FETCH  l.chapter where l.chapter.id = :chapterId")
    List<Lesson> findAllByChapterId(@Param("chapterId") Long chapterId);
    @Query("SELECT l FROM Lesson l WHERE l.chapter.id = :chapterId AND l.id = :lessonId")
    Optional<Lesson> findByIdAndChapterId(@Param("chapterId") Long chapterId,@Param("lessonId") Long lessonId);
}
