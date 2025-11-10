package com.project.lms.modules.communication.api.dto;

import com.project.lms.modules.communication.domain.Message;
import com.project.lms.modules.communication.domain.ParticipantInfo;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageResponse {
    private String id;
    private String conversationId;
    private boolean me;
    private String message;
    private ParticipantInfo sender;
    private Message.MessageStatus status;
    private Instant createdDate;
}
