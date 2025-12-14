package com.project.lms.modules.course.domain;

import com.project.lms.modules.course.api.dto.CourseSelectResponse;
import com.project.lms.modules.enrollment.domain.Enrollment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    @Query("SELECT DISTINCT c FROM Course c LEFT JOIN FETCH c.categories category WHERE " +
            "(:keyword IS NULL OR :keyword = '' OR " +
            "LOWER(c.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(c.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
            "(:status IS NULL OR c.status = :status) AND " +
            "(:difficulty IS NULL OR c.difficulty = :difficulty) AND " +
            "(:teacherId IS NULL OR c.teacherId = :teacherId) AND " +
            "(:categoryId IS NULL OR category.id = :categoryId)")
    Page<Course> searchCourses(@Param("keyword") String keyword,
                               @Param("status") CourseStatus status,
                               @Param("difficulty") Difficulty difficulty,
                               @Param("teacherId") Long teacherId,
                               @Param("categoryId") Long categoryId,
                               Pageable pageable);

    boolean existsByTitle(String title);

    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Course c WHERE c.title = :title AND c.id != :courseId")
    boolean existsByTitleAndIdNot(@Param("title") String title, @Param("courseId") Long courseId);

    @Query("SELECT c FROM Course c WHERE c.status = 'PUBLISHED' ORDER BY c.rating DESC")
    List<Course> findTopRatedCourses(Pageable pageable);

    @Query("SELECT c FROM Course c WHERE c.teacherId = :teacherId")
    Page<Course> findByTeacherId(@Param("teacherId") Long teacherId, Pageable pageable);

    @Query("SELECT new com.project.lms.modules.course.api.dto.CourseSelectResponse(c.id, c.title) FROM Course c WHERE c.teacherId = :teacherId")
    List<CourseSelectResponse> findCourseIdsAndTitlesByTeacher(Long teacherId);

    @Query("SELECT DISTINCT c FROM Course c " +
            "JOIN Enrollment e ON e.course.id = c.id " +
            "WHERE e.student.id = :studentId " +
            "AND e.status = :status")
    Page<Course> findEnrolledCoursesByStudentIdAndEnrollmentStatus(@Param("studentId") Long studentId, @Param("status") Enrollment.Status status, Pageable pageable);

    @Query("SELECT new com.project.lms.modules.course.api.dto.CourseSelectResponse(c.id, c.title) FROM Course c " +
            "JOIN Enrollment e ON e.course.id = c.id " +
            "WHERE e.student.id = :studentId " +
            "AND e.status = :status")
    List<CourseSelectResponse> findEnrolledCoursesByStudentIdAndEnrollmentStatus(@Param("studentId") Long studentId, @Param("status") Enrollment.Status status);

    @Query("SELECT DISTINCT c FROM Course c " +
            "LEFT JOIN FETCH c.categories " +
            "LEFT JOIN FETCH c.chapters " +
            "WHERE c.id = :courseId AND c.status = :status")
    Optional<Course> findCourseStatusByIdWithFullHierarchy(@Param("courseId") Long courseId, @Param("status") CourseStatus status);

    @Query("SELECT DISTINCT c FROM Course c " +
            "LEFT JOIN FETCH c.categories " +
            "LEFT JOIN FETCH c.chapters " +
            "WHERE c.id = :courseId")
    Optional<Course> findByIdWithFullHierarchy(@Param("courseId") Long courseId);

    @Query("SELECT c FROM Course c LEFT JOIN FETCH c.chapters WHERE c.id = :id")
    Optional<Course> findByIdWithChapters(@Param("id") Long id);

    Integer countByTeacherId(Long teacherId);

    boolean existsByIdAndTeacherId(Long id, Long teacherId);
}