package com.project.lms.modules.communication.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.lms.infrastructure.config.RedisConfig;
import com.project.lms.modules.communication.api.dto.NotificationDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationPublisher {
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public void publish(NotificationDto notificationDto) {
        try {
            String messageJson = objectMapper.writeValueAsString(notificationDto);

            stringRedisTemplate.convertAndSend(RedisConfig.NOTIFICATION_TOPIC, messageJson);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }
}
