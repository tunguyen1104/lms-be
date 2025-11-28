package com.project.lms.modules.communication.api;

import com.project.lms.modules.auth.application.AuthenticationService;
import com.project.lms.modules.auth.infrastructure.JwtTokenUtils;
import com.project.lms.modules.communication.application.SseService;
import com.project.lms.shared.enums.TokenType;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {
    SseService sseService;
    AuthenticationService authenticationService;
    JwtTokenUtils jwtTokenUtils;

    @GetMapping("/stream")
    public SseEmitter stream(@RequestParam String token) {
        authenticationService.validateAccessToken(token);
        Long userId = jwtTokenUtils.extractUserId(token, TokenType.ACCESS_TOKEN);
        return sseService.subscribe(userId);
    }
}
