package com.project.lms.modules.communication.api;

import com.project.lms.modules.communication.application.SocketIOService;
import com.project.lms.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/websocket")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Log4j2
@Tag(name = "WebSocket Management", description = "APIs for WebSocket connection status and real-time features")
@SecurityRequirement(name = "Bearer Authentication")
public class WebSocketController {
    
    SocketIOService socketIOService;

    @Operation(
            summary = "Check if user is online",
            description = "Check if a specific user has any active WebSocket connections. Returns true if user has at least one device connected."
    )
    @GetMapping("/users/{userId}/online-status")
    @PreAuthorize("hasRole('TEACHER') or hasRole('STUDENT')")
    public ResponseEntity<?> isUserOnline(@PathVariable Long userId) {
        log.info("Request to check online status for user: {}", userId);

        boolean isOnline = socketIOService.isUserOnline(userId);

        return ResponseEntity.ok(
                ApiResponse.builder()
                        .status(ApiResponse.Status.SUCCESS)
                        .data(Map.of(
                                "userId", userId,
                                "isOnline", isOnline
                        ))
                        .build()
        );
    }
}
