package com.project.lms.modules.communication.api.dto;

import com.project.lms.modules.communication.domain.Conversation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Setter
@Getter
public class ConversationRequest implements Serializable {
    
    @NotNull(message = "Conversation type is required")
    private Conversation.ConversationType type; // DIRECT or GROUP

    @NotNull(message = "Participant IDs are required")
    @Size(min = 1, message = "At least one participant is required")
    private List<Long> participantIds; // Danh sách ID user muốn chat
}
