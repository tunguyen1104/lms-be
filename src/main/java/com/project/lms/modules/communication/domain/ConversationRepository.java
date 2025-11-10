package com.project.lms.modules.communication.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConversationRepository extends MongoRepository<Conversation, String> {
    Optional<Conversation> findByParticipantsHash(String hash);

    @Query("{'participants.userId' : ?0}")
    Page<Conversation> findAllByParticipantIdsContains(Long userId, Pageable pageable);

    @Query("{'participants.userId' : ?0, 'participants.fullName' : {$regex : ?1, $options: 'i'}}")
    Page<Conversation> searchByParticipantName(Long userId, String keyword, Pageable pageable);
}
