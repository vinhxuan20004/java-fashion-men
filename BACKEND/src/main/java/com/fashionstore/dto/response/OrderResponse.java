package com.fashionstore.dto.response;

import com.fashionstore.model.Address;
import com.fashionstore.model.OrderItem;
import com.fashionstore.model.OrderStatus;
import com.fashionstore.model.PaymentMethod;
import com.fashionstore.model.PaymentStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private String id;
    private String orderNumber;
    private String userId;
    private UserResponse user;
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
