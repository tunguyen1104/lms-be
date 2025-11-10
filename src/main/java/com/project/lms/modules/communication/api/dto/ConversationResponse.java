package com.project.lms.modules.communication.api.dto;

import com.project.lms.modules.communication.domain.Conversation;
import com.project.lms.modules.communication.domain.ParticipantInfo;
import lombok.*;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationResponse implements Serializable {
    private String id;
    private Conversation.ConversationType type;
    private String participantsHash;
    private String conversationAvatar;
    private String conversationName;
    private List<ParticipantInfo> participants;
    private Instant createdDate;
    private Instant modifiedDate;
}
