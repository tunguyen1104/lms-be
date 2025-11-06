package com.project.lms.modules.user.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleRequest {
    
    @NotBlank(message = "Role name is required")
    private String name;
    
    private String description;
}
