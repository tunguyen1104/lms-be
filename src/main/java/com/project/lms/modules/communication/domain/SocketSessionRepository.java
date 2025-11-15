package com.project.lms.modules.communication.domain;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SocketSessionRepository extends CrudRepository<SocketSession, String> {
    boolean existsByUserIdAndStatus(Long userId, SocketSession.SessionStatus status);

    List<SocketSession> findByUserIdAndStatus(Long userId, SocketSession.SessionStatus status);
}
