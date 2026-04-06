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
@Document(collection = "reviews")
public class Review {
    @Id
    private String id;

    @Field("product")
    private String productId;

    @Field("user")
    private String userId;

    @Field("order")
    private String orderId;

    private int rating;
    private String comment;
    private boolean isApproved;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
