package com.project.lms.modules.communication.api.dto;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
@Builder
public class NotificationDto {
    Long receiverId;
    String title;
    String message;
}
