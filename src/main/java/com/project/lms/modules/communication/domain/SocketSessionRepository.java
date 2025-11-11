package com.project.lms.modules.communication.domain;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SocketSessionRepository extends CrudRepository<SocketSession, String> {
    boolean existsByUserIdAndStatus(Long userId, SocketSession.SessionStatus status);
}
