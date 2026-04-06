package com.fashionstore.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "messages")
public class Message {
    @Id
    private String id;

    private String name;
    private String email;
    private String phone;
    private String subject;
    @Field("content")
    private String message;
    private String replyContent;
    
    public enum Status { NEW, READ, REPLIED }
    public enum SenderType { USER, ADMIN }

    @Builder.Default
    private Status status = Status.NEW;

    @Builder.Default
    private SenderType senderType = SenderType.USER;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt;
}
