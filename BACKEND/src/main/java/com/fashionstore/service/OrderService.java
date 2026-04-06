package com.fashionstore.service;

import com.fashionstore.dto.request.OrderRequest;
import com.fashionstore.dto.response.OrderResponse;
import com.fashionstore.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(String userId, OrderRequest request);
    OrderResponse getById(String id);
    Page<OrderResponse> getUserOrders(String userId, String status, Pageable pageable);
    Page<OrderResponse> getAllOrders(Pageable pageable, String userId, String status);
    OrderResponse updateStatus(String id, String status);
    void cancelOrder(String id, String userId, String reason);
}
