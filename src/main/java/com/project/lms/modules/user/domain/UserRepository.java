package com.project.lms.modules.user.domain;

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

    @Query("select u from User u where u.email=:email AND u.Id != :id")
    Optional<User> findUserByEmailAndIdNot(@Param("email") String email, @Param("id") Long id);
}