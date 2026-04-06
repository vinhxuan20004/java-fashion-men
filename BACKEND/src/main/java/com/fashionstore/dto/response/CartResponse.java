package com.fashionstore.dto.response;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartResponse {
    private String id;
    private String userId;
    private List<CartItemResponse> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItemResponse {
        private String id; // items need an ID for frontend iteration
        private String productId;
        private String variantId;
        private int quantity;
        private ProductResponse product; // Full details for rendering
        private String size;
        private String color;
        private double price;
    }
}
