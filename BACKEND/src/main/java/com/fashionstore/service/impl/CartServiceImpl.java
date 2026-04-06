package com.fashionstore.service.impl;

import com.fashionstore.dto.request.AddToCartRequest;
import com.fashionstore.dto.response.CartResponse;
import com.fashionstore.dto.response.ProductResponse;
import com.fashionstore.model.Cart;
import com.fashionstore.model.Product;
import com.fashionstore.model.Variant;
import com.fashionstore.repository.CartRepository;
import com.fashionstore.repository.ProductRepository;
import com.fashionstore.repository.UserRepository;
import com.fashionstore.service.CartService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Override
    public CartResponse getCart(String userId) {
        if (userId == null) return null;

        // 1. Try finding by ID (Standard)
        Optional<Cart> cartOpt = cartRepository.findByUserId(userId);

        // 2. Resilience: If not found, check if there's a legacy cart by Email
        if (cartOpt.isEmpty()) {
            userRepository.findById(userId).ifPresent(user -> {
                String email = user.getEmail();
                if (email != null) {
                    cartRepository.findByUserId(email).ifPresent(legacyCart -> {
                        // Migrate legacy cart to new ID
                        legacyCart.setUserId(userId);
                        cartRepository.save(legacyCart);
                    });
                }
            });
            // Re-fetch after potential migration
            cartOpt = cartRepository.findByUserId(userId);
        }

        Cart cart = cartOpt.orElseGet(() -> 
            cartRepository.save(Cart.builder().userId(userId).items(new ArrayList<>()).build())
        );

        return convertToResponse(cart);
    }

    @Override
    public CartResponse addToCart(String userId, AddToCartRequest request) {
        if (userId == null) {
            throw new RuntimeException("Bạn cần đăng nhập để thực hiện thao tác này");
        }
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> Cart.builder().userId(userId).items(new ArrayList<>()).build());

        Optional<Cart.CartItem> existingItem = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(request.getProductId()) &&
                        java.util.Objects.equals(request.getVariantId(), i.getVariantId()))
                .findFirst();

        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(existingItem.get().getQuantity() + request.getQuantity());
        } else {
            cart.getItems().add(Cart.CartItem.builder()
                    .productId(request.getProductId())
                    .variantId(request.getVariantId())
                    .quantity(request.getQuantity())
                    .build());
        }

        cart = cartRepository.save(cart);
        return convertToResponse(cart);
    }

    @Override
    public CartResponse updateCartItem(String userId, String itemId, int quantity) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        
        // In this simplified implementation, itemId is treated as productId or variantId
        cart.getItems().stream()
                .filter(i -> (i.getId() != null && i.getId().equals(itemId)) || i.getProductId().equals(itemId) || (i.getVariantId() != null && i.getVariantId().equals(itemId)))
                .findFirst()
                .ifPresent(item -> item.setQuantity(quantity));
                
        cart = cartRepository.save(cart);
        return convertToResponse(cart);
    }

    @Override
    public CartResponse removeFromCart(String userId, String itemId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        
        cart.getItems().removeIf(i -> (i.getId() != null && i.getId().equals(itemId)) || i.getProductId().equals(itemId) || (i.getVariantId() != null && i.getVariantId().equals(itemId)));
        
        cart = cartRepository.save(cart);
        return convertToResponse(cart);
    }

    @Override
    public void clearCart(String userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.setItems(new ArrayList<>());
            cartRepository.save(cart);
        });
    }

    private CartResponse convertToResponse(Cart cart) {
        List<CartResponse.CartItemResponse> itemResponses = cart.getItems().stream().map(item -> {
            CartResponse.CartItemResponse res = CartResponse.CartItemResponse.builder()
                    .id(item.getId() != null ? item.getId() : (item.getProductId() + "_" + (item.getVariantId() != null ? item.getVariantId() : "base")))
                    .productId(item.getProductId())
                    .variantId(item.getVariantId())
                    .quantity(item.getQuantity())
                    .build();
            
            // Enrich with product data
            productRepository.findById(item.getProductId()).ifPresent(product -> {
                res.setProduct(modelMapper.map(product, ProductResponse.class));
                res.setPrice(product.getSalePrice() != null ? product.getSalePrice() : product.getPrice());
                
                if (item.getVariantId() != null && product.getVariants() != null) {
                    product.getVariants().stream()
                            .filter(v -> item.getVariantId().equalsIgnoreCase(v.getSku()))
                            .findFirst()
                            .ifPresent(v -> {
                                res.setSize(v.getSize());
                                res.setColor(v.getColor());
                            });
                }
            });
            
            return res;
        }).collect(Collectors.toList());

        return CartResponse.builder()
                .id(cart.getId())
                .userId(cart.getUserId())
                .items(itemResponses)
                .build();
    }
}
