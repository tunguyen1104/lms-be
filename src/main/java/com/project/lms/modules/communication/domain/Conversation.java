package com.project.lms.modules.communication.domain;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.MongoId;

import java.time.Instant;
import java.util.List;

@Document(collection = "conversations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Conversation {
    
    @MongoId
    private String id;

    private ConversationType type;

    @Indexed(unique = true)
    private String participantsHash;

    @Indexed
    private List<Long> participantIds;

    private List<ParticipantInfo> participants;

    @CreatedDate
    private Instant createdDate;

    @LastModifiedDate
    private Instant modifiedDate;

    public enum ConversationType {
        DIRECT,
        GROUP
    }
}
