package com.fashionstore.service.impl;

import com.fashionstore.dto.request.MessageRequest;
import com.fashionstore.model.Message;
import com.fashionstore.repository.MessageRepository;
import com.fashionstore.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {
    private final MessageRepository messageRepository;
    private final com.fashionstore.service.SocketService socketService;

    @Override
    public Message create(MessageRequest request) {
        Message message = Message.builder()
                .name(request.getName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .subject(request.getSubject())
                .message(request.getMessage())
                .status(Message.Status.NEW)
                .senderType(Message.SenderType.USER)
                .createdAt(LocalDateTime.now())
                .build();
        message = messageRepository.save(message);

        // Emit realtime message for admin
        com.fashionstore.dto.response.MessageResponse socketPayload = com.fashionstore.dto.response.MessageResponse.builder()
                .id(message.getId())
                .name(message.getName())
                .email(message.getEmail())
                .message(message.getMessage())
                .status(message.getStatus().name())
                .senderType(message.getSenderType().name())
                .createdAt(message.getCreatedAt())
                .build();
        
        System.out.println("[SocketIO] Emitting 'new_message' for: " + message.getEmail());
        socketService.sendMessage("new_message", socketPayload);

        return message;
    }

    @Override
    public void updateStatus(String id, Message.Status status) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found"));
        message.setStatus(status);
        message.setUpdatedAt(LocalDateTime.now());
        messageRepository.save(message);
    }

    @Override
    public Message reply(String id, String replyContent) {
        Message original = messageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Message not found"));

        // 1. Mark the specific message being replied to as REPLIED (for status tracking)
        original.setStatus(Message.Status.REPLIED);
        original.setUpdatedAt(LocalDateTime.now());
        messageRepository.save(original);

        // 2. CREATE A NEW MESSAGE DOCUMENT FOR THE REPLY (This makes it a Chat bubble)
        Message replyMsg = Message.builder()
                .name("Admin")
                .email(original.getEmail())
                .message(replyContent)
                .status(Message.Status.READ)
                .senderType(Message.SenderType.ADMIN)
                .createdAt(LocalDateTime.now())
                .build();
        
        Message savedReply = messageRepository.save(replyMsg);

        // 3. Emit realtime update via socket
        com.fashionstore.dto.response.MessageResponse replyPayload = com.fashionstore.dto.response.MessageResponse.builder()
                .id(savedReply.getId())
                .name(savedReply.getName())
                .email(savedReply.getEmail())
                .message(savedReply.getMessage())
                .status(savedReply.getStatus().name())
                .senderType(savedReply.getSenderType().name())
                .createdAt(savedReply.getCreatedAt())
                .build();

        System.out.println("[SocketIO] Emitting 'reply_received' for: " + savedReply.getEmail());
        socketService.sendMessage("reply_received", replyPayload);

        return savedReply;
    }

    @Override
    public void delete(String id) {
        messageRepository.deleteById(id);
    }

    @Override
    public List<Message> getAll() {
        return messageRepository.findAll();
    }

    @Override
    public List<Message> getByEmail(String email) {
        return messageRepository.findByEmail(email);
    }

    @Override
    public java.util.Map<String, Object> getConversations() {
        try {
            List<Message> allMessages = messageRepository.findAll();
            System.out.println("[DB] Found total messages: " + (allMessages != null ? allMessages.size() : 0));
            
            if (allMessages == null || allMessages.isEmpty()) {
                return java.util.Map.of("conversations", java.util.Collections.emptyList());
            }
            
            List<com.fashionstore.dto.response.ConversationResponse> conversations = allMessages.stream()
                    .filter(m -> m.getEmail() != null)
                    .collect(java.util.stream.Collectors.groupingBy(m -> m.getEmail().trim().toLowerCase()))
                    .entrySet().stream()
                    .map(entry -> {
                        String email = entry.getKey();
                        List<Message> messages = entry.getValue();
                        Message latest = messages.stream()
                                .max(java.util.Comparator.comparing(m -> m.getCreatedAt() != null ? m.getCreatedAt() : LocalDateTime.MIN))
                                .orElse(null);
                        
                        long unreadCount = messages.stream()
                                .filter(m -> m.getStatus() == Message.Status.NEW)
                                .count();
                        
                        return com.fashionstore.dto.response.ConversationResponse.builder()
                                .email(email)
                                .name(latest != null ? latest.getName() : "Unknown")
                                .userName(latest != null ? latest.getName() : "Unknown")
                                .lastMessage(latest != null ? 
                                    (latest.getSenderType() == Message.SenderType.ADMIN ? "Bạn: " : "") + latest.getMessage() : "")
                                .lastCreatedAt(latest != null ? latest.getCreatedAt() : null)
                                .unreadCount(unreadCount)
                                .status(unreadCount > 0 ? "UNREAD" : "READ")
                                .build();
                    })
                    .sorted(java.util.Comparator.comparing((com.fashionstore.dto.response.ConversationResponse cr) -> 
                            cr.getLastCreatedAt() != null ? cr.getLastCreatedAt() : LocalDateTime.MIN).reversed())
                    .collect(java.util.stream.Collectors.toList());

            return java.util.Map.of("conversations", conversations);
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR in getConversations: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Override
    public java.util.Map<String, Object> getConversationHistory(String email) {
        try {
            List<Message> history = messageRepository.findByEmailOrderByCreatedAtAsc(email);
            List<com.fashionstore.dto.response.MessageResponse> responses = history.stream()
                    .map(m -> {
                        // Support for OLD replyContent (backward compatibility)
                        com.fashionstore.dto.response.MessageResponse.MessageReplyDetail oldReply = null;
                        if (m.getReplyContent() != null && !m.getReplyContent().isEmpty()) {
                            oldReply = com.fashionstore.dto.response.MessageResponse.MessageReplyDetail.builder()
                                    .message(m.getReplyContent())
                                    .repliedAt(m.getUpdatedAt() != null ? m.getUpdatedAt() : m.getCreatedAt())
                                    .build();
                        }

                        return com.fashionstore.dto.response.MessageResponse.builder()
                                .id(m.getId())
                                .name(m.getName())
                                .email(m.getEmail())
                                .message(m.getMessage())
                                .senderType(m.getSenderType() != null ? m.getSenderType().name() : "USER")
                                .status(m.getStatus().name())
                                .createdAt(m.getCreatedAt())
                                .reply(oldReply) // Keep this for transition
                                .build();
                    })
                    .collect(java.util.stream.Collectors.toList());

            return java.util.Map.of("messages", responses);
        } catch (Exception e) {
            System.err.println("ERROR fetching history for " + email + ": " + e.getMessage());
            throw e;
        }
    }

    @Override
    public com.fashionstore.dto.response.MessageResponse adminSend(String email, String message) {
        Message adminMsg = Message.builder()
                .name("Admin")
                .email(email.trim().toLowerCase())
                .message(message)
                .status(Message.Status.READ)
                .senderType(Message.SenderType.ADMIN)
                .createdAt(LocalDateTime.now())
                .build();

        Message saved = messageRepository.save(adminMsg);

        com.fashionstore.dto.response.MessageResponse payload = com.fashionstore.dto.response.MessageResponse.builder()
                .id(saved.getId())
                .name(saved.getName())
                .email(saved.getEmail())
                .message(saved.getMessage())
                .status(saved.getStatus().name())
                .senderType(saved.getSenderType().name())
                .createdAt(saved.getCreatedAt())
                .build();

        System.out.println("[SocketIO] adminSend → emitting 'reply_received' for: " + saved.getEmail());
        socketService.sendMessage("reply_received", payload);

        return payload;
    }
}
