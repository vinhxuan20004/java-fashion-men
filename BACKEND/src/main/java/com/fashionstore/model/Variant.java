package com.fashionstore.model;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Variant {
    private String size;
    private String color;
    private String colorCode;
    private int stock;
    private String sku;
}
