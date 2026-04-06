package com.fashionstore.service.impl;

import com.fashionstore.dto.request.OrderRequest;
import com.fashionstore.dto.response.OrderResponse;
import com.fashionstore.dto.response.UserResponse;
import com.fashionstore.model.*;
import com.fashionstore.repository.OrderRepository;
import com.fashionstore.repository.ProductRepository;
import com.fashionstore.service.CartService;
import com.fashionstore.service.OrderService;
import com.fashionstore.service.VoucherService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final com.fashionstore.repository.UserRepository userRepository;
    private final CartService cartService;
    private final VoucherService voucherService;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public OrderResponse createOrder(String userId, OrderRequest request) {
        double subtotal = 0;
        List<OrderItem> orderItems = new java.util.ArrayList<>();

        for (OrderRequest.OrderItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại: " + itemReq.getProductId()));

            double price = product.getSalePrice() != null ? product.getSalePrice() : product.getPrice();
            subtotal += price * itemReq.getQuantity();

            // Basic Variant finding - finding the first matching size/color is a simplified logic
            Variant variant = null;
            if (itemReq.getVariantId() != null && product.getVariants() != null) {
                variant = product.getVariants().stream()
                        .filter(v -> v.getSku().equals(itemReq.getVariantId()))
                        .findFirst()
                        .orElse(null);
            }

            orderItems.add(OrderItem.builder()
                    .productId(product.getId())
                    .variantId(itemReq.getVariantId())
                    .name(product.getName())
                    .image(product.getImages().isEmpty() ? null : product.getImages().get(0))
                    .size(variant != null ? variant.getSize() : null)
                    .color(variant != null ? variant.getColor() : null)
                    .quantity(itemReq.getQuantity())
                    .price(price)
                    .build());
            
            // Note: In real life, we should decrement stock here
        }

        double discount = 0;
        String voucherCode = request.getVoucherCode();
        if (voucherCode != null && !voucherCode.isEmpty()) {
            Voucher voucher = voucherService.validate(voucherCode, subtotal);
            if (voucher.getType() == Voucher.Type.PERCENT) {
                discount = subtotal * (voucher.getValue() / 100);
                if (voucher.getMaxDiscount() > 0 && discount > voucher.getMaxDiscount()) {
                    discount = voucher.getMaxDiscount();
                }
            } else {
                discount = voucher.getValue();
            }
        }

        double shippingFee = 30000; // Fixed shipping for now
        if (subtotal >= 1000000) shippingFee = 0; // Free for orders over 1M

        double total = subtotal - discount + shippingFee;

        String orderNumber = "ORD-" + System.currentTimeMillis() + "-" + java.util.UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        System.out.println("[Antigravity] Creating order with number: " + orderNumber);

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .userId(userId)
                .items(orderItems)
                .shippingAddress(request.getShippingAddress())
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(PaymentStatus.PENDING)
                .orderStatus(OrderStatus.PENDING)
                .subtotal(subtotal)
                .discountAmount(discount)
                .shippingFee(shippingFee)
                .totalAmount(total)
                .voucherCode(voucherCode)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        order = orderRepository.save(order);
        
        // Clear User's Cart
        cartService.clearCart(userId);

        return convertToResponse(order);
    }

    @Override
    public OrderResponse getById(String id) {
        if (id == null) {
            throw new RuntimeException("ID đơn hàng không được để trống");
        }
        System.out.println("Fetching order details for ID: " + id);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));
        return convertToResponse(order);
    }

    @Override
    public Page<OrderResponse> getUserOrders(String userId, String status, Pageable pageable) {
        OrderStatus orderStatus = null;
        if (status != null && !status.trim().isEmpty()) {
            try {
                orderStatus = OrderStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("[Orders] Invalid status received: " + status);
            }
        }

        System.out.println("[Orders] Searching for userId: " + userId + " with status: " + orderStatus);

        if (orderStatus != null) {
            Page<Order> results = orderRepository.findByUserIdAndOrderStatus(userId, orderStatus, pageable);
            System.out.println("[Orders] Found " + results.getTotalElements() + " orders for filtered status " + orderStatus);
            return results.map(this::convertToResponse);
        }

        Page<Order> results = orderRepository.findByUserId(userId, pageable);
        System.out.println("[Orders] Found " + results.getTotalElements() + " orders for ALL status for user " + userId);
        return results.map(this::convertToResponse);
    }

    @Override
    public Page<OrderResponse> getAllOrders(Pageable pageable, String userId, String status) {
        OrderStatus orderStatus = null;
        if (status != null && !status.isEmpty()) {
            try {
                orderStatus = OrderStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                // Ignore invalid status
            }
        }

        if (userId != null && !userId.isEmpty()) {
            if (orderStatus != null) {
                return orderRepository.findByUserIdAndOrderStatus(userId, orderStatus, pageable)
                        .map(this::convertToResponse);
            }
            return orderRepository.findByUserId(userId, pageable)
                    .map(this::convertToResponse);
        } else if (orderStatus != null) {
            return orderRepository.findByOrderStatus(orderStatus, pageable)
                    .map(this::convertToResponse);
        }

        return orderRepository.findAll(pageable)
                .map(this::convertToResponse);
    }

    @Override
    public OrderResponse updateStatus(String id, String status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));
        
        order.setOrderStatus(OrderStatus.valueOf(status));
        order.setUpdatedAt(LocalDateTime.now());
        
        // If delivered, mark paid for COD
        if (OrderStatus.DELIVERED.name().equals(status) && order.getPaymentMethod() == PaymentMethod.COD) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }

        order = orderRepository.save(order);
        return convertToResponse(order);
    }

    private OrderResponse convertToResponse(Order order) {
        OrderResponse response = modelMapper.map(order, OrderResponse.class);
        
        // Populate user details if missing (including legacy email-based userId)
        if (order.getUserId() != null) {
            System.out.println("Processing userId for enrichment: " + order.getUserId());
            if (order.getUserId().contains("@")) {
                // Legacy email-based userId
                userRepository.findByEmail(order.getUserId()).ifPresent(user -> {
                    response.setUser(modelMapper.map(user, UserResponse.class));
                });
            } else {
                // standard ObjectId-based userId
                String userId = order.getUserId();
                if (userId != null && !userId.isEmpty()) {
                    userRepository.findById(userId).ifPresentOrElse(
                        user -> response.setUser(modelMapper.map(user, UserResponse.class)),
                        () -> {
                            // Fallback to email just in case some records don't contain @ but are still email-based
                            userRepository.findByEmail(userId).ifPresent(user -> {
                                response.setUser(modelMapper.map(user, UserResponse.class));
                            });
                        }
                    );
                }
            }
        }

        // Fill missing item details (for legacy orders or products without full data in order record)
        if (response.getItems() != null) {
            for (OrderItem item : response.getItems()) {
                if (item.getName() == null || item.getImage() == null || item.getSize() == null || item.getColor() == null) {
                    String pId = item.getProductId();
                    if (isValidObjectId(pId)) {
                        try {
                            productRepository.findById(pId).ifPresent(product -> {
                                if (item.getName() == null) item.setName(product.getName());
                                if (item.getImage() == null && product.getImages() != null && !product.getImages().isEmpty()) {
                                    item.setImage(product.getImages().get(0));
                                }
                                
                                // Try to find variant details if missing
                                if (item.getVariantId() != null && (item.getSize() == null || item.getColor() == null)) {
                                    if (product.getVariants() != null) {
                                        product.getVariants().stream()
                                                .filter(v -> item.getVariantId().equals(v.getSku()))
                                                .findFirst()
                                                .ifPresent(v -> {
                                                    if (item.getSize() == null) item.setSize(v.getSize());
                                                    if (item.getColor() == null) item.setColor(v.getColor());
                                                });
                                    }
                                }
                            });
                        } catch (Exception e) {
                            // Fail silently for enrichment
                        }
                    }
                }
            }
        }
        
        return response;
    }

    private boolean isValidObjectId(String id) {
        if (id == null || id.length() != 24) return false;
        return id.matches("^[0-9a-fA-F]{24}$");
    }

    @Override
    public void cancelOrder(String id, String userId, String reason) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Bạn không có quyền hủy đơn hàng này");
        }

        if (order.getOrderStatus() != OrderStatus.PENDING && order.getOrderStatus() != OrderStatus.CONFIRMED) {
            throw new RuntimeException("Đơn hàng không thể hủy ở trạng thái hiện tại");
        }

        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);
    }
}
