package com.project.lms.shared.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "socket")
public class SocketProperties {
    
    private Server server = new Server();

    @Getter
    @Setter
    public static class Server {
        private String host = "localhost";
        private Integer port = 9092;
        private Integer bossThreads = 1;
        private Integer workerThreads = 100;
        private Boolean allowCustomRequests = true;
        private Integer upgradeTimeout = 10000;
        private Integer pingTimeout = 60000;
        private Integer pingInterval = 25000;
    }
}
