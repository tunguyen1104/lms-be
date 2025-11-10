package com.project.lms.modules.communication.application;

import com.project.lms.modules.communication.api.dto.MessageRequest;
import com.project.lms.modules.communication.api.dto.MessageResponse;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Log4j2
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MessageService {
    
    AuthenticationFacade authenticationFacade;
    ConversationRepository conversationRepository;
    MessageRepository messageRepository;

    @Transactional(readOnly = true)
    public Page<MessageResponse> getMessages(String conversationId, int pageNumber, int pageSize) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Fetching messages for conversation: {} by user: {} - page: {}, size: {}",
                conversationId, currentUser.getId(), pageNumber, pageSize);

        conversationRepository.findById(conversationId)
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND))
                .getParticipants()
                .stream()
                .filter(p -> currentUser.getId().equals(p.getUserId()))
                .findAny()
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND));

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize,
                Sort.by("createdDate").descending());

        Page<Message> messagePage = messageRepository.findAllByConversationId(conversationId, pageable);
        log.info("Found {} messages in conversation: {} (page {}/{})",
                messagePage.getNumberOfElements(), conversationId, pageNumber, messagePage.getTotalPages());

        return messagePage.map(message -> toMessageResponse(message, currentUser.getId()));
    }

    @Transactional
    public MessageResponse createMessage(MessageRequest request) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Creating message for conversation: {} by user: {}", 
                request.getConversationId(), currentUser.getId());

        conversationRepository.findById(request.getConversationId())
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND))
                .getParticipants()
                .stream()
                .filter(p -> currentUser.getId().equals(p.getUserId()))
                .findAny()
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND));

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

        return toMessageResponse(message, currentUser.getId());
    }

    @Transactional(readOnly = true)
    public Page<MessageResponse> searchMessages(String conversationId, String keyword, int pageNumber, int pageSize) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Searching messages in conversation: {} with keyword: '{}' by user: {} - page: {}, size: {}",
                conversationId, keyword, currentUser.getId(), pageNumber, pageSize);

        // Validate user is participant
        conversationRepository.findById(conversationId)
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND))
                .getParticipants()
                .stream()
                .filter(p -> currentUser.getId().equals(p.getUserId()))
                .findAny()
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND));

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

    @Transactional
    public void markMessageAsRead(String messageId) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Marking message as read: {} by user: {}", messageId, currentUser.getId());

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new AppException(ErrorCode.MESSAGE_NOT_FOUND));

        // Validate user is participant of the conversation
        conversationRepository.findById(message.getConversationId())
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND))
                .getParticipants()
                .stream()
                .filter(p -> currentUser.getId().equals(p.getUserId()))
                .findAny()
                .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND));

        // Only update if not already read and user is not the sender
        if (!message.getStatus().equals(Message.MessageStatus.READ)
                && !currentUser.getId().equals(message.getSender().getUserId())) {
            message.setStatus(Message.MessageStatus.READ);
            messageRepository.save(message);
            log.info("Message marked as read: {}", messageId);
        } else {
            log.info("Message already read or user is sender: {}", messageId);
        }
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
