package com.project.lms.modules.auth.api.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Builder
@Getter
@Setter
public class RegisterResponse {
    private String username;
    private String email;
}
