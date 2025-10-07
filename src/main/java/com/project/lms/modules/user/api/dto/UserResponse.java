package com.project.lms.modules.user.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String fullName;
    private String email;
    private String userName;
    private Boolean enabled;
    private String role;
    private String avatarUrl;
    private String bio;
    private String learningGoals;
}