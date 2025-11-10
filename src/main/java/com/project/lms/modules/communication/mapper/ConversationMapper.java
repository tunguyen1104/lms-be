package com.project.lms.modules.communication.mapper;

import com.project.lms.modules.communication.api.dto.ConversationResponse;
import com.project.lms.modules.communication.domain.Conversation;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ConversationMapper {
    ConversationResponse toConversationResponse(Conversation conversation);
}
