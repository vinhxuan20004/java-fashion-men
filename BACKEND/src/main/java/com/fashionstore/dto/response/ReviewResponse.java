package com.fashionstore.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponse {
    private String id;
    private String productId;
    private String userId;
    private String orderId;
    private String userName;
    private String productName;
    private int rating;
    private String comment;
    private boolean isApproved;
    private LocalDateTime createdAt;
}
