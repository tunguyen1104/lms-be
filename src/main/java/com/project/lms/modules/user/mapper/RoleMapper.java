package com.project.lms.modules.user.mapper;

import com.project.lms.modules.user.api.dto.RoleRequest;
import com.project.lms.modules.user.api.dto.RoleResponse;
import com.project.lms.modules.user.domain.Role;
import org.springframework.stereotype.Component;

@Component
public class RoleMapper {
    
    public RoleResponse toResponse(Role role) {
        if (role == null) {
            return null;
        }
        
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .createdAt(role.getCreatedAt())
                .updatedAt(role.getUpdatedAt())
                .build();
    }
    
    public Role toEntity(RoleRequest request) {
        if (request == null) {
            return null;
        }
        
        Role role = new Role();
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        
        return role;
    }
    
    public void updateEntity(Role role, RoleRequest request) {
        if (request == null || role == null) {
            return;
        }
        
        role.setName(request.getName());
        role.setDescription(request.getDescription());
    }
}
