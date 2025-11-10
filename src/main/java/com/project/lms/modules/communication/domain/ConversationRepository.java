package com.project.lms.modules.communication.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface ConversationRepository extends MongoRepository<Conversation, String> {
    @Query("{'participants.userId' : ?0}")
    Page<Conversation> findAllByParticipantIdsContains(Long userId, Pageable pageable);
}
