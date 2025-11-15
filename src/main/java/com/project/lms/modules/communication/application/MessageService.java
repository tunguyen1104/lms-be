package com.project.lms.modules.communication.application;

import com.project.lms.modules.communication.api.dto.MessageRequest;
import com.project.lms.modules.communication.api.dto.MessageResponse;
import com.project.lms.modules.communication.domain.Conversation;
import com.project.lms.modules.communication.domain.ConversationRepository;
import com.project.lms.modules.communication.domain.Message;
import com.project.lms.modules.communication.domain.MessageRepository;
import com.project.lms.modules.communication.domain.ParticipantInfo;
import com.project.lms.modules.user.domain.User;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Log4j2
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MessageService {
    
    AuthenticationFacade authenticationFacade;
    ConversationRepository conversationRepository;
    MessageRepository messageRepository;
    SocketIOService socketIOService;

    public Page<MessageResponse> getMessages(String conversationId, int pageNumber, int pageSize) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Fetching messages for conversation: {} by user: {} - page: {}, size: {}",
                conversationId, currentUser.getId(), pageNumber, pageSize);

        validateUserInConversation(conversationId, currentUser.getId());

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize,
                Sort.by("createdDate").descending());

        Page<Message> messagePage = messageRepository.findAllByConversationId(conversationId, pageable);
        log.info("Found {} messages in conversation: {} (page {}/{})",
                messagePage.getNumberOfElements(), conversationId, pageNumber, messagePage.getTotalPages());

        return messagePage.map(message -> toMessageResponse(message, currentUser.getId()));
    }

    public MessageResponse createMessage(MessageRequest request) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Creating message for conversation: {} by user: {}", 
                request.getConversationId(), currentUser.getId());

        Conversation conversation = validateUserInConversation(request.getConversationId(), currentUser.getId());

        Message message = Message.builder()
                .conversationId(request.getConversationId())
                .message(request.getMessage())
                .sender(ParticipantInfo.builder()
                        .userId(currentUser.getId())
                        .username(currentUser.getUsername())
                        .fullName(currentUser.getFullName())
                        .avatarUrl(currentUser.getAvatarUrl())
                        .build())
                .createdDate(Instant.now())
                .status(Message.MessageStatus.SENT)
                .build();

        message = messageRepository.save(message);
        log.info("Message created successfully: {}", message.getId());

        // Broadcast new message to all participants via WebSocket
        MessageResponse response = toMessageResponse(message, currentUser.getId());
        socketIOService.broadcastNewMessage(
                conversation.getId(),
                conversation.getParticipantIds(),
                response
        );
        log.info("📤 Broadcasted message to {} participants", conversation.getParticipantIds().size());

        return response;
    }

    public Page<MessageResponse> searchMessages(String conversationId, String keyword, int pageNumber, int pageSize) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Searching messages in conversation: {} with keyword: '{}' by user: {} - page: {}, size: {}",
                conversationId, keyword, currentUser.getId(), pageNumber, pageSize);

        validateUserInConversation(conversationId, currentUser.getId());

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize,
                Sort.by("createdDate").descending());

        Page<Message> messagePage;
        if (keyword == null || keyword.trim().isEmpty()) {
            // If no keyword, return all messages
            messagePage = messageRepository.findAllByConversationId(conversationId, pageable);
        } else {
            // Search by keyword
            messagePage = messageRepository.searchByConversationIdAndKeyword(conversationId, keyword, pageable);
        }

        log.info("Found {} messages matching search in conversation: {}", 
                messagePage.getNumberOfElements(), conversationId);

        return messagePage.map(message -> toMessageResponse(message, currentUser.getId()));
    }

    public void markMessagesAsRead(List<String> messageIds) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Marking {} messages as read by user: {}", messageIds.size(), currentUser.getId());

        if (messageIds.isEmpty()) {
            log.warn("No message IDs provided for marking as read");
            return;
        }

        // Batch fetch all messages
        List<Message> messages = messageRepository.findAllById(messageIds);
        
        if (messages.isEmpty()) {
            log.warn("No messages found for provided IDs");
            return;
        }

        // Track which messages were actually updated
        List<Message> updatedMessages = new ArrayList<>();
        
        // Validate user is participant in all conversations and collect messages to update
        for (Message message : messages) {
            try {
                validateUserInConversation(message.getConversationId(), currentUser.getId());

                // Only update if not already read and user is not the sender
                if (!message.getStatus().equals(Message.MessageStatus.READ)
                        && !currentUser.getId().equals(message.getSender().getUserId())) {
                    message.setStatus(Message.MessageStatus.READ);
                    updatedMessages.add(message);
                }
            } catch (Exception e) {
                log.error("Failed to validate or prepare message {} for read: {}", message.getId(), e.getMessage());
            }
        }

        // Batch save all updated messages at once
        if (!updatedMessages.isEmpty()) {
            messageRepository.saveAll(updatedMessages);
            log.debug("Batch saved {} messages", updatedMessages.size());
            
            // Send WebSocket notifications only for messages that were actually updated
            for (Message message : updatedMessages) {
                try {
                    socketIOService.notifyMessageRead(
                            message.getSender().getUserId(),
                            message.getId(),
                            currentUser.getId()
                    );
                } catch (Exception e) {
                    log.error("Failed to notify read status for message {}: {}", message.getId(), e.getMessage());
                }
            }
        }
        
        log.info("📬 Marked {} out of {} messages as read by user {}", 
                updatedMessages.size(), messageIds.size(), currentUser.getId());
    }

    public MessageResponse getLastMessage(String conversationId) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Fetching last message for conversation: {} by user: {}", conversationId, currentUser.getId());

        validateUserInConversation(conversationId, currentUser.getId());

        return messageRepository.findTopByConversationIdOrderByCreatedDateDesc(conversationId)
                .map(message -> {
                    log.info("Found last message: {} in conversation: {}", message.getId(), conversationId);
                    return toMessageResponse(message, currentUser.getId());
                })
                .orElseGet(() -> {
                    log.info("No messages found in conversation: {} - returning null", conversationId);
                    return null;
                });
    }

    /**
     * Validates that the user is a participant of the specified conversation.
     * Throws AppException with CONVERSATION_NOT_FOUND if conversation doesn't exist
     * or user is not a participant.
     *
     * @param conversationId The ID of the conversation to validate
     * @param userId The ID of the user to check
     * @throws AppException if conversation not found or user is not a participant
     */
    private Conversation validateUserInConversation(String conversationId, Long userId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND));

        conversation.getParticipants()
                .stream()
                .filter(p -> userId.equals(p.getUserId()))
                .findAny()
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND));
        return conversation;
    }

    private MessageResponse toMessageResponse(Message message, Long currentUserId) {
        return MessageResponse.builder()
                .id(message.getId())
                .conversationId(message.getConversationId())
                .message(message.getMessage())
                .sender(message.getSender())
                .createdDate(message.getCreatedDate())
                .status(message.getStatus())
                .me(currentUserId.equals(message.getSender().getUserId()))
                .build();
    }
}
