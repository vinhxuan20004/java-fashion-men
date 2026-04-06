package com.fashionstore.config;

import com.corundumstudio.socketio.SocketIOServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PreDestroy;

@Configuration
@Slf4j
public class SocketIOConfig {

    @Value("${socket.port:8085}")
    private Integer port;

    @Value("${socket.host:localhost}")
    private String host;

    private SocketIOServer server;

    @Bean
    public SocketIOServer socketIOServer() {
        com.corundumstudio.socketio.Configuration config = new com.corundumstudio.socketio.Configuration();
        config.setHostname(host);
        config.setPort(port);
        config.setAllowHeaders("*");
        // Using wildcard for dev environment
        config.setOrigin("*");

        // Use custom Jackson support with JavaTimeModule for LocalDateTime support
        config.setJsonSupport(new CustomJsonSupport());
        
        server = new SocketIOServer(config);
        
        // Add connection/disconnection listeners for logging
        server.addConnectListener(client -> {
            System.out.println("Client connected: " + client.getSessionId());
        });
        
        server.addDisconnectListener(client -> {
            System.out.println("Client disconnected: " + client.getSessionId());
        });

        return server;
    }

    /**
     * Custom JSON support class for Socket.io that enables Java 8 date/time types
     */
    private static class CustomJsonSupport extends com.corundumstudio.socketio.protocol.JacksonJsonSupport {
        public CustomJsonSupport() {
            // Register Java 8 Time Module in the constructor
            super(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
            // Access the internal ObjectMapper to disable timestamp writing
            // In netty-socketio, the internal field is named objectMapper
            this.objectMapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        }
    }

    @Bean
    public CommandLineRunner socketServerRunner(SocketIOServer server) {
        return args -> {
            try {
                server.start();
                log.info("Socket.io server started on port: {}", port);
            } catch (Exception e) {
                log.error("Failed to start Socket.io server", e);
            }
        };
    }

    @PreDestroy
    public void stopSocketServer() {
        if (server != null) {
            server.stop();
        }
    }
}
