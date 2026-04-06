package com.fashionstore.service;

import com.fashionstore.dto.request.AddToCartRequest;
import com.fashionstore.dto.response.CartResponse;

public interface CartService {
    CartResponse getCart(String userId);
    CartResponse addToCart(String userId, AddToCartRequest request);
    CartResponse updateCartItem(String userId, String itemId, int quantity);
    CartResponse removeFromCart(String userId, String itemId);
    void clearCart(String userId);
}
