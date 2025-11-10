package com.project.lms.modules.communication.domain;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParticipantInfo {
    private Long userId;
    private String username;
    private String fullName;
    private String avatarUrl;
}
