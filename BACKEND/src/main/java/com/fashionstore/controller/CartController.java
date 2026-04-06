package com.fashionstore.controller;

import com.fashionstore.dto.request.AddToCartRequest;
import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.dto.response.CartResponse;
import com.fashionstore.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.fashionstore.security.UserDetailsImpl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    private String getUserId(UserDetails userDetails) {
        if (userDetails instanceof UserDetailsImpl) {
            return ((UserDetailsImpl) userDetails).getId();
        }
        return userDetails != null ? userDetails.getUsername() : null;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(cartService.getCart(getUserId(userDetails))));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addToCart(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody AddToCartRequest request) {
        return ResponseEntity.ok(ApiResponse.success(cartService.addToCart(getUserId(userDetails), request), "Đã thêm vào giỏ hàng"));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateCartItem(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String itemId,
            @Valid @RequestBody com.fashionstore.dto.request.UpdateQuantityRequest request) {
        return ResponseEntity.ok(ApiResponse.success(cartService.updateCartItem(getUserId(userDetails), itemId, request.getQuantity())));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> removeFromCart(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String itemId) {
        return ResponseEntity.ok(ApiResponse.success(cartService.removeFromCart(getUserId(userDetails), itemId), "Đã xóa khỏi giỏ hàng"));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart(@AuthenticationPrincipal UserDetails userDetails) {
        cartService.clearCart(getUserId(userDetails));
        return ResponseEntity.ok(ApiResponse.success(null, "Đã làm trống giỏ hàng"));
    }
}
