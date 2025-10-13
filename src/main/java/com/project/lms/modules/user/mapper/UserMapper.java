package com.project.lms.modules.user.mapper;

import com.project.lms.modules.user.api.dto.UserResponse;
import com.project.lms.modules.user.domain.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface UserMapper {
    @Mapping(target = "role", source = "role.name")
    UserResponse toUserResponse(User user);
}