package com.fashionstore.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "carts_v2")
public class Cart {
    @Id
    private String id;
    @Indexed(unique = true, name = "userId_1")
    private String userId;
    @Builder.Default
    private List<CartItem> items = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItem {
        @Id
        private String id;
        private String productId;
        private String variantId;
        private int quantity;
    }
}
