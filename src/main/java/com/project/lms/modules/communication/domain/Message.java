package com.project.lms.modules.communication.domain;

import jakarta.persistence.Id;
import lombok.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {
    @Id
    private String id;

    @Indexed
    private String conversationId;

    private String message;
    private ParticipantInfo sender;

    @Indexed
    private Instant createdDate;

    private MessageStatus status;

    public enum MessageStatus {
        SENT,
        DELIVERED,
        READ
    }
}