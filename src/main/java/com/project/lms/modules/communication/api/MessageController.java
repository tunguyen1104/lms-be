package com.project.lms.modules.communication.api;

import com.project.lms.modules.communication.api.dto.MessageRequest;
import com.project.lms.modules.communication.application.MessageService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/messages")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
@Tag(name = "Message Management", description = "APIs for managing messages in conversations")
@SecurityRequirement(name = "Bearer Authentication")
public class MessageController {
    
    MessageService messageService;

    @Operation(
            summary = "Get messages in conversation",
            description = "Retrieve messages in a specific conversation with pagination. User must be a participant of the conversation."
    )
    @GetMapping
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> getMessages(
            @RequestParam String conversationId,
            @RequestParam(defaultValue = "1", required = false) int pageNumber,
            @RequestParam(defaultValue = "20", required = false) int pageSize) {
        log.info("Request to get messages for conversation: {} - page: {}, size: {}",
                conversationId, pageNumber, pageSize);

        var messages = messageService.getMessages(conversationId, pageNumber, pageSize);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(messages)
                        .build()
        );
    }

    @Operation(
            summary = "Send message",
            description = "Send a new message to a conversation. User must be a participant of the conversation."
    )
    @PostMapping
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> createMessage(@Valid @RequestBody MessageRequest request) {
        log.info("Request to create message for conversation: {}", request.getConversationId());

        var messageResponse = messageService.createMessage(request);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(messageResponse)
                        .message("Message sent successfully")
                        .build()
        );
    }

    @Operation(
            summary = "Search messages",
            description = "Search messages in a conversation by keyword with pagination. User must be a participant of the conversation."
    )
    @GetMapping("/search")
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> searchMessages(
            @RequestParam String conversationId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1", required = false) int pageNumber,
            @RequestParam(defaultValue = "20", required = false) int pageSize) {
        log.info("Request to search messages in conversation: {} with keyword: '{}' - page: {}, size: {}",
                conversationId, keyword, pageNumber, pageSize);

        var messages = messageService.searchMessages(conversationId, keyword, pageNumber, pageSize);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(messages)
                        .build()
        );
    }

    @Operation(
            summary = "Mark messages as read",
            description = "Mark multiple messages as read. User must be a participant of the conversation and not the sender of these messages."
    )
    @PutMapping("/read")
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> markMessagesAsRead(@RequestBody @NotNull List<String> messageIds) {
        log.info("Request to mark {} messages as read", messageIds.size());

        messageService.markMessagesAsRead(messageIds);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .message(String.format("%d message(s) marked as read", messageIds.size()))
                        .build()
        );
    }

    @Operation(
            summary = "Get last message of conversation",
            description = "Retrieve the most recent message in a specific conversation. Returns null if conversation has no messages. User must be a participant of the conversation."
    )
    @GetMapping("/last")
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> getLastMessage(@RequestParam String conversationId) {
        log.info("Request to get last message for conversation: {}", conversationId);

        var lastMessage = messageService.getLastMessage(conversationId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(lastMessage)
                        .message(lastMessage == null ? "No messages in conversation" : null)
                        .build()
        );
    }
}
