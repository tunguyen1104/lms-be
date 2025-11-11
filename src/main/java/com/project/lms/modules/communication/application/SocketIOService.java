package com.project.lms.modules.communication.application;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.lms.modules.auth.infrastructure.JwtTokenUtils;
import com.project.lms.modules.communication.api.dto.MessageResponse;
import com.project.lms.modules.communication.domain.SocketSession;
import com.project.lms.modules.communication.domain.SocketSessionRepository;
import com.project.lms.shared.enums.TokenType;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Log4j2
public class SocketIOService {

    private final SocketIOServer socketIOServer;
    private final SocketSessionRepository socketSessionRepository;
    private final JwtTokenUtils jwtTokenUtils;
    private final ObjectMapper objectMapper;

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

    public void broadcastNewMessage(String conversationId, List<Long> participantIds, MessageResponse messageResponse) {
        if (participantIds == null || participantIds.isEmpty()) {
            log.warn("⚠️ No participants to broadcast message to - ConversationId: {}", conversationId);
            return;
        }

        log.info("📤 Broadcasting new message - ConversationId: {}, MessageId: {}, Sender: {}, Participants: {} users",
                conversationId, messageResponse.getId(), messageResponse.getSender().getUserId(), participantIds.size());

        // Broadcast to each participant's personal room with personalized message
        broadcastViaUserRooms(participantIds, messageResponse);

        log.info("📊 Broadcast complete - ConversationId: {}, MessageId: {}, Sent to {} users",
                conversationId, messageResponse.getId(), participantIds.size());
    }

    private void broadcastViaUserRooms(List<Long> participantIds, MessageResponse baseMessage) {
        Long senderId = baseMessage.getSender().getUserId();

        for (Long participantId : participantIds) {
            try {
                MessageResponse personalizedMessage = MessageResponse.builder()
                        .id(baseMessage.getId())
                        .conversationId(baseMessage.getConversationId())
                        .message(baseMessage.getMessage())
                        .sender(baseMessage.getSender())
                        .status(baseMessage.getStatus())
                        .createdDate(baseMessage.getCreatedDate())
                        .me(participantId.equals(senderId))
                        .build();

                String messageJson = objectMapper.writeValueAsString(personalizedMessage);

                String userRoom = "user:" + participantId;
                socketIOServer.getRoomOperations(userRoom).sendEvent("new_message", messageJson);

                log.debug("✅ Message broadcasted to room: {} (UserId: {}, me: {})",
                        userRoom, participantId, personalizedMessage.isMe());
            } catch (JsonProcessingException e) {
                log.error("❌ Failed to serialize message for UserId {}: {}", participantId, e.getMessage());
                throw new RuntimeException("Failed to serialize message", e);
            } catch (Exception e) {
                log.error("❌ Failed to broadcast to UserId {}: {}", participantId, e.getMessage());
            }
        }
    }

    public void notifyMessageRead(Long senderId, String messageId, Long readBy) {
        if (senderId == null || messageId == null || readBy == null) {
            log.warn("⚠️ Invalid parameters for notifyMessageRead - senderId: {}, messageId: {}, readBy: {}",
                    senderId, messageId, readBy);
            return;
        }

        Map<String, Object> readStatus = Map.of(
            "messageId", messageId,
            "readBy", readBy,
            "readAt", Instant.now().toString(),
            "status", "READ"
        );

        try {
            String userRoom = "user:" + senderId;
            socketIOServer.getRoomOperations(userRoom).sendEvent("message_read", readStatus);

            log.debug("✅ Read status sent to room: {} (MessageId: {}, ReadBy: UserId: {})",
                    userRoom, messageId, readBy);
        } catch (Exception e) {
            log.error("❌ Failed to send read status to UserId {} for message {}: {}",
                    senderId, messageId, e.getMessage());
        }
    }

    public boolean isUserOnline(Long userId) {
        if (userId == null) {
            log.warn("⚠️ Cannot check online status for null userId");
            return false;
        }

        boolean isOnline = socketSessionRepository.existsByUserIdAndStatus(userId, SocketSession.SessionStatus.ACTIVE);
        log.trace("🔍 User {} online status: {}", userId, isOnline);
        return isOnline;
    }
}
