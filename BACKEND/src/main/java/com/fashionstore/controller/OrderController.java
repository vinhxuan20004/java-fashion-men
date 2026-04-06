package com.fashionstore.controller;

import com.fashionstore.dto.request.OrderRequest;
import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.dto.response.OrderResponse;
import com.fashionstore.service.OrderService;
import com.fashionstore.utils.PaginationUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.fashionstore.security.UserDetailsImpl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody OrderRequest request) {
        String userId = userDetails != null ? userDetails.getUsername() : null;
        if (userDetails instanceof UserDetailsImpl) {
            userId = ((UserDetailsImpl) userDetails).getId();
        }
        return ResponseEntity.ok(ApiResponse.success(orderService.createOrder(userId, request), "Đặt hàng thành công"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getUserOrders(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        String userId = userDetails != null ? userDetails.getUsername() : null;
        if (userDetails instanceof UserDetailsImpl) {
            userId = ((UserDetailsImpl) userDetails).getId();
        }
        Pageable pageable = PaginationUtil.getPageable(page, size, "createdAt", "DESC");
        return ResponseEntity.ok(ApiResponse.success(orderService.getUserOrders(userId, status, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getById(id)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Void>> cancelOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        String userId = userDetails != null ? userDetails.getUsername() : null;
        if (userDetails instanceof UserDetailsImpl) {
            userId = ((UserDetailsImpl) userDetails).getId();
        }
        orderService.cancelOrder(id, userId, body.get("reason"));
        return ResponseEntity.ok(ApiResponse.success(null, "Đã hủy đơn hàng"));
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getAllOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, name = "user") String userId,
            @RequestParam(required = false) String status) {
        Pageable pageable = PaginationUtil.getPageable(page, size, "createdAt", "DESC");
        return ResponseEntity.ok(ApiResponse.success(orderService.getAllOrders(pageable, userId, status)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(orderService.updateStatus(id, body.get("status")), "Cập nhật trạng thái thành công"));
    }
}
