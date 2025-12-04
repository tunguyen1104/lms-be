package com.project.lms.modules.communication.application;

import com.project.lms.modules.communication.api.dto.ConversationRequest;
import com.project.lms.modules.communication.api.dto.ConversationResponse;
import com.project.lms.modules.communication.domain.Conversation;
import com.project.lms.modules.communication.domain.ConversationRepository;
import com.project.lms.modules.communication.domain.ParticipantInfo;
import com.project.lms.modules.communication.mapper.ConversationMapper;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRepository;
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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Log4j2
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConversationService {
    
    ConversationRepository conversationRepository;
    UserRepository userRepository;
    AuthenticationFacade authenticationFacade;
    ConversationMapper conversationMapper;

    public Page<ConversationResponse> getMyConversations(int pageNumber, int pageSize) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Fetching conversations for user: {} - page: {}, size: {}", 
                currentUser.getId(), pageNumber, pageSize);
        
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, 
                Sort.by("modifiedDate").descending());
        
        Page<Conversation> conversationPage = conversationRepository
                .findAllByParticipantIdsContains(currentUser.getId(), pageable);
        
        return conversationPage.map(conversation -> 
                toConversationResponse(conversation, currentUser.getId()));
    }

    public Page<ConversationResponse> searchConversations(String keyword, int pageNumber, int pageSize) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Searching conversations for user: {} - keyword: {}, page: {}, size: {}", 
                currentUser.getId(), keyword, pageNumber, pageSize);
        
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, 
                Sort.by("modifiedDate").descending());
        
        Page<Conversation> conversationPage;
        
        if (keyword == null || keyword.trim().isEmpty()) {
            // If no keyword, return all conversations
            conversationPage = conversationRepository
                    .findAllByParticipantIdsContains(currentUser.getId(), pageable);
        } else {
            // Search by participant name
            conversationPage = conversationRepository
                    .searchByParticipantName(currentUser.getId(), keyword.trim(), pageable);
        }
        
        return conversationPage.map(conversation -> 
                toConversationResponse(conversation, currentUser.getId()));
    }

    public void createConversationWhenEnrolled(Long studentId) {
        List<Long> participantIds = new ArrayList<>();
        participantIds.add(studentId);
        ConversationRequest conversationRequest = ConversationRequest.builder()
                .type(Conversation.ConversationType.DIRECT)
                .participantIds(participantIds)
                .build();
        createConversation(conversationRequest);
    }

    public ConversationResponse createConversation(ConversationRequest request) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Creating conversation - type: {}, currentUser: {}, participants: {}",
                request.getType(), currentUser.getId(), request.getParticipantIds());

        // Validate conversation type
        if (request.getType() == Conversation.ConversationType.DIRECT && request.getParticipantIds().size() != 1) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        // Build participant list including current user
        List<Long> allParticipantIds = new ArrayList<>();
        allParticipantIds.add(currentUser.getId());
        allParticipantIds.addAll(request.getParticipantIds());

        // Remove duplicates and sort for consistent hash
        List<Long> sortedParticipantIds = allParticipantIds.stream()
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        // Generate hash for duplicate detection
        String participantsHash = generateParticipantsHash(sortedParticipantIds);

        // Check if conversation already exists
        return conversationRepository.findByParticipantsHash(participantsHash)
                .map(existingConversation -> {
                    log.info("Conversation already exists: {}", existingConversation.getId());
                    return toConversationResponse(existingConversation, currentUser.getId());
                })
                .orElseGet(() -> {
                    // Fetch all participant user info
                    List<User> users = userRepository.findAllById(sortedParticipantIds);

                    if (users.size() != sortedParticipantIds.size()) {
                        throw new AppException(ErrorCode.USER_NOT_FOUND);
                    }

                    // Build participant info list
                    List<ParticipantInfo> participantInfos = users.stream()
                            .map(user -> ParticipantInfo.builder()
                                    .userId(user.getId())
                                    .username(user.getEmail())
                                    .fullName(user.getFullName())
                                    .avatarUrl(user.getAvatarUrl())
                                    .build())
                            .collect(Collectors.toList());

                    // Create new conversation
                    Conversation newConversation = Conversation.builder()
                            .type(request.getType())
                            .participantsHash(participantsHash)
                            .participantIds(sortedParticipantIds)
                            .participants(participantInfos)
                            .build();

                    Conversation savedConversation = conversationRepository.save(newConversation);
                    log.info("Created new conversation: {}", savedConversation.getId());

                    return toConversationResponse(savedConversation, currentUser.getId());
                });
    }

    private String generateParticipantsHash(List<Long> sortedParticipantIds) {
        // Create a string with fixed-width format to prevent collision
        // e.g., [1, 23] -> "0000000001_0000000023", [12, 3] -> "0000000012_0000000003"
        String participantString = sortedParticipantIds.stream()
                .map(id -> String.format("%010d", id)) // Fixed width: 10 digits
                .collect(Collectors.joining("_"));
        
        // Generate SHA-256 hash for secure and collision-resistant identifier
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(participantString.getBytes(StandardCharsets.UTF_8));
            
            // Convert to hex string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256 algorithm not available", e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
    }

    private ConversationResponse toConversationResponse(Conversation conversation, Long currentUserId) {
        ConversationResponse response = conversationMapper.toConversationResponse(conversation);

        // For DIRECT conversations, set avatar and name from the other participant
        if (conversation.getType() == Conversation.ConversationType.DIRECT) {
            conversation.getParticipants().stream()
                    .filter(participant -> !participant.getUserId().equals(currentUserId))
                    .findFirst()
                    .ifPresent(otherParticipant -> {
                        response.setConversationName(otherParticipant.getFullName());
                        response.setConversationAvatar(otherParticipant.getAvatarUrl());
                    });
        } else {
            // For GROUP conversations, you can implement group name logic here
            response.setConversationName("Group Chat");
            response.setConversationAvatar(null);
        }

        return response;
    }
}