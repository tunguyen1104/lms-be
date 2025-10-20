package com.project.lms.modules.progress.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningProgressRepository extends JpaRepository<LearningProgress, Long> {

    Optional<LearningProgress> findByEnrollment_IdAndContentTypeAndContentId(
            Long enrollmentId, 
            ContentType contentType,
            Long contentId);

    @Query("SELECT lp FROM LearningProgress lp " +
           "WHERE lp.enrollment.id = :enrollmentId " +
           "AND lp.status = 'COMPLETED'")
    List<LearningProgress> findCompletedByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    @Query("SELECT COUNT(lp) FROM LearningProgress lp " +
           "WHERE lp.enrollment.id = :enrollmentId " +
           "AND lp.contentType = :contentType " +
           "AND lp.status = 'COMPLETED'")
    long countCompletedByEnrollmentIdAndContentType(
            @Param("enrollmentId") Long enrollmentId,
            @Param("contentType") ContentType contentType);

    @Query("SELECT COUNT(lp) FROM LearningProgress lp " +
           "WHERE lp.enrollment.id = :enrollmentId " +
           "AND lp.contentType = :contentType")
    long countByEnrollmentIdAndContentType(
            @Param("enrollmentId") Long enrollmentId,
            @Param("contentType") ContentType contentType);

    @Query("SELECT AVG(lp.completionPercentage) FROM LearningProgress lp " +
           "WHERE lp.enrollment.id = :enrollmentId")
    Double calculateAverageProgress(@Param("enrollmentId") Long enrollmentId);

    @Query("SELECT lp FROM LearningProgress lp " +
           "WHERE lp.enrollment.id = :enrollmentId " +
           "AND lp.status = 'IN_PROGRESS' " +
           "ORDER BY lp.lastAccessedAt DESC")
    List<LearningProgress> findInProgressByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    @Query("SELECT lp FROM LearningProgress lp " +
           "JOIN FETCH lp.lesson l " +
           "WHERE lp.enrollment.id = :enrollmentId " +
           "AND lp.contentType = 'LESSON' " +
           "ORDER BY l.chapter.orderIndex, l.orderIndex")
    List<LearningProgress> findLessonProgressByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    @Modifying
    @Transactional
    void deleteByEnrollment_Id(Long enrollmentId);
}
