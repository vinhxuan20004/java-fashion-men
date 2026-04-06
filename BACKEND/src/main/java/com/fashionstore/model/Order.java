package com.fashionstore.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "orders")
public class Order {
    @Id
    private String id;

    @org.springframework.data.mongodb.core.index.Indexed(unique = true, name = "orderNumber_1")
    private String orderNumber;
    private String userId;
    private List<OrderItem> items;
    private Address shippingAddress;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private OrderStatus orderStatus;
    private double totalAmount;
    private double subtotal;
    private double discountAmount;
    private double shippingFee;
    private String voucherCode;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
