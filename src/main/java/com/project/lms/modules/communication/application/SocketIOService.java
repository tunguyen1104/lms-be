package com.project.lms.modules.communication.application;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.project.lms.modules.auth.infrastructure.JwtTokenUtils;
import com.project.lms.modules.communication.domain.SocketSession;
import com.project.lms.modules.communication.domain.SocketSessionRepository;
import com.project.lms.shared.enums.TokenType;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Log4j2
public class SocketIOService {

    private final SocketIOServer socketIOServer;
    private final SocketSessionRepository socketSessionRepository;
    private final JwtTokenUtils jwtTokenUtils;

    @PostConstruct
    public void init() {
        socketIOServer.addConnectListener(this::onConnect);
        socketIOServer.addDisconnectListener(this::onDisconnect);

        socketIOServer.start();

        log.info("✅ Socket.IO server started successfully");
        log.info("📡 Listening for WebSocket connections...");
    }

    @PreDestroy
    public void destroy() {
        if (socketIOServer != null) {
            socketIOServer.stop();
            log.info("🛑 Socket.IO server stopped");
        }
    }

    private void onConnect(SocketIOClient client) {
        String sessionId = client.getSessionId().toString();
        String token = client.getHandshakeData().getSingleUrlParam("token");
        Long userId = jwtTokenUtils.extractUserId(token, TokenType.ACCESS_TOKEN);
        
        try {
            // 1. Save session to Redis for distributed tracking
            SocketSession socketSession = SocketSession.builder()
                    .socketSessionId(sessionId)
                    .userId(userId)
                    .ipAddress(client.getRemoteAddress().toString())
                    .userAgent(client.getHandshakeData().getHttpHeaders().get("User-Agent"))
                    .createdAt(Instant.now())
                    .lastActivityAt(Instant.now())
                    .status(SocketSession.SessionStatus.ACTIVE)
                    .build();

            socketSessionRepository.save(socketSession);
            log.debug("💾 Session saved to Redis: {}", sessionId);

            // 2. Join user to their personal room for targeted messages
            // This is the KEY: All devices of this user will be in "user:{userId}" room
            client.joinRoom("user:" + userId);

            log.info("✅ Client connected - SessionId: {}, UserId: {}, IP: {}, Room: user:{}",
                    sessionId, userId, client.getRemoteAddress(), userId);

            // 3. Send connection acknowledgment
            client.sendEvent("connected", Map.of(
                    "status", "success",
                    "message", "Connected to chat server",
                    "userId", userId,
                    "sessionId", sessionId,
                    "timestamp", Instant.now().toString()
            ));

        } catch (Exception e) {
            log.error("❌ Error during client connection: {}", e.getMessage(), e);
            client.sendEvent("error", Map.of(
                    "status", "error",
                    "message", "Failed to establish connection"
            ));
        }
    }

    private void onDisconnect(SocketIOClient client) {
        String sessionId = client.getSessionId().toString();
        socketSessionRepository.deleteById(sessionId);
        log.info("🔌 Client disconnected - SessionId: {}", sessionId);
    }

}
