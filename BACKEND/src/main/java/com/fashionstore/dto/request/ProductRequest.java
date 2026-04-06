package com.fashionstore.dto.request;

import com.fashionstore.model.Variant;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductRequest {
    @NotBlank(message = "Product name is required")
    private String name;

    private String description;

    @Min(value = 0, message = "Price must be positive")
    private double price;

    private Double salePrice;

    @NotBlank(message = "Category is required")
    private String categoryId;

    private String brand;
    private String material;
    private List<String> tags;
    private List<Variant> variants;
    private List<String> images;
    private boolean isFeatured;
    private boolean isActive;
}
