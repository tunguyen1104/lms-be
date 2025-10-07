package com.project.lms.shared.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@RequiredArgsConstructor
public abstract class BaseDomainEvent implements DomainEvent {
    
    private final UUID eventId = UUID.randomUUID();
    private final LocalDateTime occurredOn = LocalDateTime.now();
    
    @Override
    public String getEventType() {
        return this.getClass().getSimpleName();
    }
}