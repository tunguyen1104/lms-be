package com.project.lms.modules.enrollment.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.student s " +
            "WHERE e.id = :enrollmentId")
    Optional<Enrollment> findByIdWithStudent(@Param("enrollmentId") Long enrollmentId);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "WHERE e.id = :enrollmentId")
    Optional<Enrollment> findByIdWithCourse(@Param("enrollmentId") Long enrollmentId);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "JOIN FETCH e.student s " +
            "WHERE e.id = :enrollmentId")
    Optional<Enrollment> findByIdWithCourseAndWithStudent(@Param("enrollmentId") Long enrollmentId);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "WHERE e.student.id = :studentId AND (:status IS NULL OR e.status = :status)")
    Page<Enrollment> findByStudentIdAndStatus(@Param("status") Enrollment.Status status, @Param("studentId") Long studentId, Pageable pageable);

    boolean existsByCourse_IdAndStudent_Id(Long courseId, Long studentId);

    @Query("SELECT COUNT(e) FROM Enrollment e WHERE e.course.id = :courseId AND e.status = :status")
    long countByCourseIdAndEnrollmentStatus(@Param("courseId") Long courseId, @Param("status") Enrollment.Status status);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "JOIN FETCH e.student s " +
            "WHERE (:status IS NULL OR e.status = :status) " +
            "AND (:courseId IS NULL OR e.course.id = :courseId) " +
            "AND (:teacherId IS NULL OR e.course.teacherId = :teacherId)" +
            "AND (:studentName IS NULL OR " +
            "     LOWER(s.fullName) LIKE LOWER(CONCAT('%', :studentName, '%')) OR " +
            "     LOWER(s.email) LIKE LOWER(CONCAT('%', :studentName, '%')))")
    Page<Enrollment> searchEnrollments(
            @Param("status") Enrollment.Status status,
            @Param("courseId") Long courseId,
            @Param("studentName") String studentName,
            Long teacherId,
            Pageable pageable);

    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END FROM Enrollment e " +
            "WHERE e.course.id = :courseId AND e.student.id = :studentId AND e.status = :status")
    boolean existsByCourseIdAndStudentIdAndStatus(
            @Param("courseId") Long courseId,
            @Param("studentId") Long studentId,
            @Param("status") Enrollment.Status status);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.student s " +
            "WHERE e.course.id = :courseId " +
            "AND e.status = :status")
    List<Enrollment> findAllByCourseIdAndStatus(
            @Param("courseId") Long courseId,
            @Param("status") Enrollment.Status status);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "JOIN FETCH e.student s " +
            "WHERE e.course.id = :courseId " +
            "AND e.student.id = :studentId " +
            "AND e.status = :status")
    Optional<Enrollment> findByCourseIdAndStudentIdAndStatus(
            @Param("courseId") Long courseId,
            @Param("studentId") Long studentId,
            @Param("status") Enrollment.Status status);

    @Query("SELECT e FROM Enrollment e " +
            "WHERE e.course.id = :courseId " +
            "AND e.student.id = :studentId")
    Optional<Enrollment> findByCourseIdAndStudentId(
            @Param("courseId") Long courseId,
            @Param("studentId") Long studentId);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "WHERE e.course.id IN :courseIds " +
            "AND e.student.id = :studentId")
    List<Enrollment> findAllByCourseIdInAndStudentId(
            @Param("courseIds") Set<Long> courseIds,
            @Param("studentId") Long studentId);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "JOIN FETCH e.student s " +
            "WHERE e.student.id = :studentId " +
            "AND e.status = :status")
    List<Enrollment> findByStudentIdAndStatus(@Param("studentId") Long studentId, Enrollment.Status status);

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.course c " +
            "WHERE e.student.id = :studentId " +
            "AND e.status = 'APPROVED' " +
            "ORDER BY e.createdAt DESC")
    List<Enrollment> findStudentEnrollments(@Param("studentId") Long studentId);

    long countByStudentIdAndStatus(Long studentId, Enrollment.Status status);

    long countByStudentIdAndIsCompletedTrue(Long studentId);
}