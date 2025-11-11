package com.project.lms.modules.communication.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;

/**
 * Redis entity for storing WebSocket session information.
 * Used to track active socket connections and enable session management across distributed systems.
 */
@RedisHash(value = "socket_sessions", timeToLive = 86400)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SocketSession implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    private String socketSessionId;

    @Indexed
    private Long userId;

    private String ipAddress;
    private String userAgent;
    private Instant createdAt;
    private Instant lastActivityAt;
    private String deviceId;
    private String metadata;

    @Indexed
    private SessionStatus status;
    public enum SessionStatus {
        ACTIVE,
        INACTIVE
    }
}
