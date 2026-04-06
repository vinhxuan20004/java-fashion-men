package com.fashionstore.dto.response;

import com.fashionstore.model.Address;
import com.fashionstore.model.Role;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private String id;
    private String name;
    private String email;
    private String phone;
    private Role role;
    private boolean isActive;
    private Address address;
    private LocalDateTime createdAt;
}
