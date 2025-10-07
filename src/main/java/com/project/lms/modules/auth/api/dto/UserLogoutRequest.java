package com.project.lms.modules.auth.api.dto;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserLogoutRequest {
    private String accessToken;
    private String refreshToken;
}
