package com.fashionstore.model;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Address {
    private String fullName;
    private String phone;
    private String street;
    private String district;
    private String city;
}
