package com.project.lms.modules.enrollment.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @Query("SELECT e FROM Enrollment e " +
            "JOIN FETCH e.student s " +
            "WHERE e.id = :enrollmentId")
    Optional<Enrollment> findByIdWithStudent(@Param("enrollmentId") Long enrollmentId);

    @Query("SELECT e FROM Enrollment e " +
           "JOIN FETCH e.course c " +
           "JOIN FETCH e.student s " +
           "WHERE e.student.id = :studentId")
    Page<Enrollment> findByStudentId(@Param("studentId") Long studentId, Pageable pageable);

    boolean existsByCourse_IdAndStudent_Id(Long courseId, Long studentId);
}