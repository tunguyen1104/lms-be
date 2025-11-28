package com.project.lms.modules.communication.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.lms.modules.communication.api.dto.NotificationDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisNotificationSubscriber {
    private final ObjectMapper objectMapper;
    private final SseService sseService;

    // This method is triggered by the MessageListenerAdapter config
    public void onMessage(String message, String channel) {
        try {
            NotificationDto notificationDto = objectMapper.readValue(message, NotificationDto.class);

            // 2. Try to find the user on THIS server
            // If the user is connected to Server B, Server A will run this,
            // find no emitter, and simply do nothing (which is correct).
            sseService.pushNotificationToLocalUser(notificationDto.getReceiverId(), notificationDto.getMessage());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }
}
