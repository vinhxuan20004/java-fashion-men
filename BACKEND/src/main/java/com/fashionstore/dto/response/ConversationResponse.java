package com.fashionstore.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationResponse {
    private String email;
    private String userName; // Matches front-end: name or userName
    private String name;     // Direct match for conv.name
    private String lastMessage;
    private LocalDateTime lastCreatedAt; // Renamed from lastMessageTime
    private long unreadCount;
    private String status;   // UNREAD or READ
}
