package com.fashionstore.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "products")
public class Product {
    @Id
    private String id;

    private String name;

    @Indexed(unique = true, name = "slug_1")
    private String slug;

    private String description;
    private double price;
    private Double salePrice;
    private String categoryId;
    private String brand;
    private String material;
    private List<Variant> variants = new java.util.ArrayList<>();
    private List<String> images;
    private boolean isFeatured;
    private boolean isActive;

    private java.time.LocalDateTime createdAt = java.time.LocalDateTime.now();
    private java.time.LocalDateTime updatedAt;
}
