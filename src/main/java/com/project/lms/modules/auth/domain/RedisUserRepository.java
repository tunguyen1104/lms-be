package com.project.lms.modules.auth.domain;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RedisUserRepository extends CrudRepository<RedisUser, String> {

    Optional<RedisUser> findByVerificationToken(String verificationToken);
    
    boolean existsByEmail(String email);
}