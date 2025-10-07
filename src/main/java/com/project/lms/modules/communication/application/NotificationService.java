package com.project.lms.modules.communication.application;

import com.project.lms.modules.user.domain.UserCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationService {
    
    @EventListener
    public void handleUserCreated(UserCreatedEvent event) {
    }
    
    private void sendWelcomeNotification(String email, String fullName) {
        // Implementation for sending welcome notification
        log.info("Welcome notification sent to {} at {}", fullName, email);
    }
}