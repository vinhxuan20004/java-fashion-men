package com.fashionstore.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {
    private String id;
    private String name;
    private String email;
    private String message; // Mapped from Message.content
    private String senderType; // USER or ADMIN
    private MessageReplyDetail reply; // Nested for msg.reply.message
    private String status;
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MessageReplyDetail {
        private String message; // Mapped from Message.replyContent
        private LocalDateTime repliedAt;
    }
}
