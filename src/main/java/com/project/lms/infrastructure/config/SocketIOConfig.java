package com.project.lms.infrastructure.config;

import com.corundumstudio.socketio.AuthorizationResult;
import com.corundumstudio.socketio.SocketIOServer;
import com.corundumstudio.socketio.Transport;
import com.corundumstudio.socketio.protocol.JacksonJsonSupport;
import com.project.lms.modules.auth.application.AuthenticationService;
import com.project.lms.shared.config.ApplicationProperties;
import com.project.lms.shared.config.SocketProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@Log4j2
public class SocketIOConfig {

    private final SocketProperties socketProperties;
    private final AuthenticationService authenticationService;
    private final ApplicationProperties applicationProperties;

    @Bean
    public SocketIOServer socketIOServer() {
        com.corundumstudio.socketio.Configuration config = new com.corundumstudio.socketio.Configuration();
        
        SocketProperties.Server server = socketProperties.getServer();
        
        // Server configuration
        config.setHostname(server.getHost());
        config.setPort(server.getPort());
        
        // Thread configuration
        config.setBossThreads(server.getBossThreads());
        config.setWorkerThreads(server.getWorkerThreads());
        
        // Transport configuration
        config.setTransports(Transport.WEBSOCKET, Transport.POLLING);
        config.setAllowCustomRequests(server.getAllowCustomRequests());
        
        // Timeout configuration
        config.setUpgradeTimeout(server.getUpgradeTimeout());
        config.setPingTimeout(server.getPingTimeout());
        config.setPingInterval(server.getPingInterval());
        
        // JSON support
        config.setJsonSupport(new JacksonJsonSupport());
        
        // CORS configuration - read from application.yml
        String allowedOrigins = applicationProperties.getCors().getAllowedOrigins();
        config.setOrigin(allowedOrigins);
        log.info("CORS allowed origins: {}", allowedOrigins);
        
        // Authentication configuration
        // Validate JWT token before allowing WebSocket connection
        config.setAuthorizationListener(data -> {
            try {
                // Extract token from URL parameter: ws://localhost:9092?token=eyJhbGc...
                String token = data.getSingleUrlParam("token");
                
                if (token == null || token.trim().isEmpty()) {
                    log.warn("❌ WebSocket connection rejected: No token provided from IP: {}", 
                            data.getAddress());
                    return AuthorizationResult.FAILED_AUTHORIZATION;
                }
                
                // Validate token using AuthenticationService
                authenticationService.validateAccessToken(token);
                
                log.info("✅ WebSocket connection authorized with valid token from IP: {}", 
                        data.getAddress());
                return AuthorizationResult.SUCCESSFUL_AUTHORIZATION;
                
            } catch (Exception e) {
                log.warn("❌ WebSocket connection rejected: Invalid token - {} from IP: {}", 
                        e.getMessage(), data.getAddress());
                return AuthorizationResult.FAILED_AUTHORIZATION;
            }
        });

        SocketIOServer socketIOServer = new SocketIOServer(config);
        
        log.info("Socket.IO server configured on {}:{}", server.getHost(), server.getPort());
        log.info("Transport modes: WebSocket, Polling");
        log.info("Worker threads: {}, Boss threads: {}", server.getWorkerThreads(), server.getBossThreads());
        
        return socketIOServer;
    }
}
