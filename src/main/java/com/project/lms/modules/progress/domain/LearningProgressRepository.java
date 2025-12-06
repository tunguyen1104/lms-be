package com.project.lms.modules.progress.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningProgressRepository extends JpaRepository<LearningProgress, Long> {

    Optional<LearningProgress> findByEnrollment_IdAndContentTypeAndContentId(
            Long enrollmentId,
            ContentType contentType,
            Long contentId);

    @Query("SELECT COUNT(lp) FROM LearningProgress lp " +
            "WHERE lp.enrollment.id = :enrollmentId " +
            "AND lp.contentType = :contentType " +
            "AND lp.status = :progressStatus")
    long countProgressStatusByEnrollmentIdAndContentType(
            @Param("enrollmentId") Long enrollmentId,
            @Param("contentType") ContentType contentType,
            @Param("progressStatus") ProgressStatus progressStatus);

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
            "AND lp.status = :progressStatus " +
            "ORDER BY lp.lastAccessedAt DESC")
    List<LearningProgress> findProgressStatusByEnrollmentId(@Param("enrollmentId") Long enrollmentId, @Param("progressStatus") ProgressStatus progressStatus);

    @Query("SELECT lp FROM LearningProgress lp " +
            "JOIN FETCH lp.lesson l " +
            "WHERE lp.enrollment.id = :enrollmentId " +
            "AND lp.contentType = :contentType " +
            "ORDER BY l.chapter.orderIndex, l.orderIndex")
    List<LearningProgress> findLessonProgressByEnrollmentId(@Param("enrollmentId") Long enrollmentId, @Param("contentType") ContentType contentType);

    @Modifying
    void deleteByEnrollment_Id(Long enrollmentId);

    @Query("SELECT COUNT(lp) FROM LearningProgress lp " +
            "WHERE lp.enrollment.id = :enrollmentId " +
            "AND lp.status = 'COMPLETED' " +
            "AND lp.contentType = 'LESSON'")
    long countByEnrollmentIdAndStatus(@Param("enrollmentId") Long enrollmentId,
                                      @Param("status") ProgressStatus status);

    @Query("SELECT SUM(lp.timeSpentSeconds) FROM LearningProgress lp where lp.enrollment.id = :enrollmentId")
    long sumLearningHoursByEnrollmentId(@Param("enrollmentId") Long enrollmentId);
}
