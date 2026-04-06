package com.fashionstore.model;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {
    private String productId;
    private String variantId;
    private String name;
    private String image;
    private String size;
    private String color;
    private int quantity;
    private double price;
}
