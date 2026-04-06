package com.fashionstore.service;

import com.corundumstudio.socketio.SocketIOServer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
@RequiredArgsConstructor
public class SocketService {
    private final SocketIOServer server;

    @PostConstruct
    public void init() {
        // Handle custom events if needed
        server.addEventListener("ping", String.class, (client, data, ackSender) -> {
            client.sendEvent("pong", "pong");
        });
    }

    public void sendMessage(String event, Object data) {
        server.getBroadcastOperations().sendEvent(event, data);
    }
}
