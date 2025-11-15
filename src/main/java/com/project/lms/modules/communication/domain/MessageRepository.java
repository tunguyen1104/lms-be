package com.project.lms.modules.communication.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MessageRepository extends MongoRepository<Message, String> {
    Page<Message> findAllByConversationId(String conversationId, Pageable pageable);
    
    @Query("{'conversationId': ?0, 'message': {$regex: ?1, $options: 'i'}}")
    Page<Message> searchByConversationIdAndKeyword(String conversationId, String keyword, Pageable pageable);
    
    Optional<Message> findTopByConversationIdOrderByCreatedDateDesc(String conversationId);
}
