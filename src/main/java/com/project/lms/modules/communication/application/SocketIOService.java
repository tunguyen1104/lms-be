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
                    .connectedAt(Instant.now())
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

            // 4. Broadcast user online status to all connected clients
            broadcastUserOnlineStatus(userId, true);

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
        
        try {
            // 1. Get session info before deletion to access userId
            SocketSession session = socketSessionRepository.findById(sessionId).orElse(null);
            
            if (session != null) {
                Long userId = session.getUserId();
                
                // 2. Leave user room before deleting session
                String userRoom = "user:" + userId;
                client.leaveRoom(userRoom);
                log.debug("👋 Client left room: {}", userRoom);

                log.info("🔌 Client disconnected - SessionId: {}, UserId: {}, Room: {}",
                        sessionId, userId, userRoom);

                // 3. Delete session from Redis
                socketSessionRepository.deleteById(sessionId);
                
                // 4. Use a small delay to allow any in-flight connections to complete
                // then check if user truly has no more active connections
                try {
                    Thread.sleep(100); // 100ms delay to handle race conditions
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                
                // Double-check: verify both Socket.IO room AND Redis sessions
                boolean hasActiveClients = !socketIOServer.getRoomOperations(userRoom).getClients().isEmpty();
                boolean hasActiveSessions = socketSessionRepository.existsByUserIdAndStatus(userId, SocketSession.SessionStatus.ACTIVE);
                
                if (!hasActiveClients && !hasActiveSessions) {
                    broadcastUserOnlineStatus(userId, false);
                    log.debug("👤 User {} is now completely offline", userId);
                }
            } else {
                // Session not found, just delete
                socketSessionRepository.deleteById(sessionId);
                log.warn("⚠️ Client disconnected but session not found in Redis - SessionId: {}", sessionId);
            }
        } catch (Exception e) {
            log.error("❌ Error during client disconnection: {}", e.getMessage(), e);
        }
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

        String userRoom = "user:" + userId;
        boolean isOnline = !socketIOServer.getRoomOperations(userRoom).getClients().isEmpty();
        
        // If Redis shows online but no actual clients, clean up stale sessions
        if (!isOnline && socketSessionRepository.existsByUserIdAndStatus(userId, SocketSession.SessionStatus.ACTIVE)) {
            log.warn("⚠️ Found stale Redis session for userId: {}. Cleaning up...", userId);
            List<SocketSession> staleSessions = socketSessionRepository.findByUserIdAndStatus(userId, SocketSession.SessionStatus.ACTIVE);
            staleSessions.forEach(session -> socketSessionRepository.deleteById(session.getSocketSessionId()));
            log.info("🧹 Cleaned up {} stale session(s) for userId: {}", staleSessions.size(), userId);
        }
        
        log.trace("🔍 User {} online status: {} (actual clients: {})", userId, isOnline, 
                socketIOServer.getRoomOperations(userRoom).getClients().size());
        return isOnline;
    }

    private void broadcastUserOnlineStatus(Long userId, boolean isOnline) {
        try {
            String eventName = isOnline ? "user_online" : "user_offline";
            Map<String, Object> statusData = Map.of(
                "userId", userId,
                "timestamp", Instant.now().toString()
            );

            String statusJson = objectMapper.writeValueAsString(statusData);

            // Broadcast to all connected clients
            socketIOServer.getBroadcastOperations().sendEvent(eventName, statusJson);

            log.debug("📢 Broadcasted {} status for userId: {}", isOnline ? "online" : "offline", userId);
        } catch (JsonProcessingException e) {
            log.error("❌ Failed to serialize user status for userId {}: {}", userId, e.getMessage());
        } catch (Exception e) {
            log.error("❌ Failed to broadcast user status for userId {}: {}", userId, e.getMessage());
        }
    }

    public void notifyEnrollmentRequest(Long teacherId, Object enrollmentData) {
        if (teacherId == null || enrollmentData == null) {
            log.warn("⚠️ Invalid parameters for notifyEnrollmentRequest - teacherId: {}, enrollmentData: {}",
                    teacherId, enrollmentData);
            return;
        }

        try {
            String enrollmentJson = objectMapper.writeValueAsString(enrollmentData);
            String userRoom = "user:" + teacherId;
            
            socketIOServer.getRoomOperations(userRoom).sendEvent("enrollment_request", enrollmentJson);

            log.info("✅ Enrollment request notification sent to teacher ID: {}", teacherId);
        } catch (JsonProcessingException e) {
            log.error("❌ Failed to serialize enrollment data for teacher {}: {}", teacherId, e.getMessage());
            throw new RuntimeException("Failed to serialize enrollment data", e);
        } catch (Exception e) {
            log.error("❌ Failed to send enrollment notification to teacher {}: {}", teacherId, e.getMessage());
        }
    }

    public void notifyEnrollmentStatusUpdate(Long studentId, Object enrollmentData) {
        if (studentId == null || enrollmentData == null) {
            log.warn("⚠️ Invalid parameters for notifyEnrollmentStatusUpdate - studentId: {}, enrollmentData: {}",
                    studentId, enrollmentData);
            return;
        }

        try {
            String enrollmentJson = objectMapper.writeValueAsString(enrollmentData);
            String userRoom = "user:" + studentId;
            
            socketIOServer.getRoomOperations(userRoom).sendEvent("enrollment_status_update", enrollmentJson);

            log.info("✅ Enrollment status update sent to student ID: {}", studentId);
        } catch (JsonProcessingException e) {
            log.error("❌ Failed to serialize enrollment data for student {}: {}", studentId, e.getMessage());
            throw new RuntimeException("Failed to serialize enrollment data", e);
        } catch (Exception e) {
            log.error("❌ Failed to send enrollment status update to student {}: {}", studentId, e.getMessage());
        }
    }
}
