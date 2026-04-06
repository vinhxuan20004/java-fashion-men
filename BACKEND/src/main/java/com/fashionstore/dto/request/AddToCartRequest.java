package com.fashionstore.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddToCartRequest {
    @NotBlank(message = "Product ID is required")
    private String productId;

    private String variantId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;
}
