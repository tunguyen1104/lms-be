package com.project.lms.modules.user.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @Query("select u from User u where u.email=:email")
    Optional<User> findUserByEmail(@Param("email") String email);

    boolean existsByEmail(String email);

    @Query("select u from User u where u.email=:email AND u.id != :id")
    Optional<User> findUserByEmailAndIdNot(@Param("email") String email, @Param("id") Long id);

    @Query(value = "SELECT DISTINCT u FROM User u " +
           "LEFT JOIN FETCH u.role r " +
           "LEFT JOIN Enrollment e ON e.student.id = u.id " +
           "LEFT JOIN Course c ON c.id = e.course.id " +
           "WHERE (:search IS NULL OR :search = '' OR " +
           "       LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "       LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:role IS NULL OR r.name = :role) " +
           "AND (:courseName IS NULL OR :courseName = '' OR " +
           "     LOWER(c.title) LIKE LOWER(CONCAT('%', :courseName, '%')))",
           countQuery = "SELECT COUNT(DISTINCT u) FROM User u " +
           "LEFT JOIN u.role r " +
           "LEFT JOIN Enrollment e ON e.student.id = u.id " +
           "LEFT JOIN Course c ON c.id = e.course.id " +
           "WHERE (:search IS NULL OR :search = '' OR " +
           "       LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "       LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:role IS NULL OR r.name = :role) " +
           "AND (:courseName IS NULL OR :courseName = '' OR " +
           "     LOWER(c.title) LIKE LOWER(CONCAT('%', :courseName, '%')))")
    Page<User> searchUsers(@Param("search") String search,
                           @Param("courseName") String courseName,
                           @Param("role") UserRole role,
                           Pageable pageable);
}