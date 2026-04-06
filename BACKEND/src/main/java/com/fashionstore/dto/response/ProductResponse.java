package com.fashionstore.dto.response;

import com.fashionstore.model.Variant;
import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private String id;
    private String name;
    private String slug;
    private String description;
    private double price;
    private Double salePrice;
    private String categoryId;
    private String brand;
    private String material;
    private List<Variant> variants;
    private List<String> images;
    private boolean isFeatured;
    private boolean isActive;
}
