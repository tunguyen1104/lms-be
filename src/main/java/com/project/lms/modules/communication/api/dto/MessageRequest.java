package com.project.lms.modules.communication.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Setter;
import lombok.Getter;

@Getter
@Setter
public class MessageRequest {
    @NotBlank(message = "Conversation ID is required")
    private String conversationId;

    @NotBlank(message = "Message cannot be empty")
    private String message;
}
