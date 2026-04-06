package com.fashionstore.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "users")
public class User {
    @Id
    private String id;

    @Indexed(unique = true, name = "email_1")
    private String email;

    private String password;
    private String name;
    private String phone;
    private Role role;
    private Boolean isActive;
    private Address address;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
