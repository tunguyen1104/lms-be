package com.project.lms.modules.communication.application;

import com.project.lms.modules.communication.api.dto.ConversationResponse;
import com.project.lms.modules.communication.domain.Conversation;
import com.project.lms.modules.communication.domain.ConversationRepository;
import com.project.lms.modules.communication.mapper.ConversationMapper;
import com.project.lms.modules.user.domain.User;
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


@Log4j2
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConversationService {
    
    ConversationRepository conversationRepository;
    AuthenticationFacade authenticationFacade;
    ConversationMapper conversationMapper;

    @Transactional(readOnly = true)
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