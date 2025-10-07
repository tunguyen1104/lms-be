package com.project.lms.shared.mapper;

import com.project.lms.modules.user.api.dto.UserResponse;
import com.project.lms.modules.user.domain.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "role", source = "role.name")
    UserResponse toUserResponse(User user);
}