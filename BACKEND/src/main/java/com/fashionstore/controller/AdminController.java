package com.fashionstore.controller;

import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.model.Order;
import com.fashionstore.model.OrderStatus;
import com.fashionstore.model.Role;
import com.fashionstore.model.User;
import com.fashionstore.repository.OrderRepository;
import com.fashionstore.repository.ProductRepository;
import com.fashionstore.repository.ReviewRepository;
import com.fashionstore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardStats() {
        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalUsers", userRepository.count());
            stats.put("totalProducts", productRepository.count());
            stats.put("totalOrders", orderRepository.count());
            
            List<Order> allOrders = orderRepository.findAll();
            boolean dataFixed = false;
            
            for (Order o : allOrders) {
                try {
                    boolean modified = false;
                    // Fix 0 revenue
                    if (o.getTotalAmount() <= 0 && o.getItems() != null && !o.getItems().isEmpty()) {
                        System.out.println("DEBUG: Fixing 0 revenue for Order ID: " + o.getId());
                        double sub = o.getItems().stream()
                                .mapToDouble(item -> item.getPrice() * item.getQuantity())
                                .sum();
                        double total = sub + (o.getShippingFee() > 0 ? o.getShippingFee() : (sub >= 1000000 ? 0 : 30000));
                        o.setTotalAmount(total);
                        o.setSubtotal(sub);
                        if (o.getShippingFee() <= 0) o.setShippingFee(sub >= 1000000 ? 0 : 30000);
                        modified = true;
                    }
                    
                    // Fix Duplicate/Null Order Number
                    if (o.getOrderNumber() == null || o.getOrderNumber().isEmpty()) {
                        String newOrderNumber = "ORD-" + System.currentTimeMillis() + "-" + o.getId().substring(o.getId().length() - 4);
                        System.out.println("DEBUG: Assigning unique Order Number: " + newOrderNumber);
                        o.setOrderNumber(newOrderNumber);
                        modified = true;
                    }
                    
                    if (modified) {
                        orderRepository.save(o);
                        dataFixed = true;
                    }
                } catch (Exception e) {
                    System.err.println("DEBUG ERROR during order fix for " + o.getId() + ": " + e.getMessage());
                }
            }
            
            if (dataFixed) allOrders = orderRepository.findAll();

            double totalRevenue = allOrders.stream()
                    .mapToDouble(Order::getTotalAmount)
                    .sum();
            
            stats.put("totalRevenue", totalRevenue);
            
            // Add monthly stats placeholder
            stats.put("monthlyRevenue", totalRevenue * 0.15);
            stats.put("revenueGrowth", 12.5);
            stats.put("ordersGrowth", 5.2);
            stats.put("usersGrowth", 2.4);

            return ResponseEntity.ok(ApiResponse.success(stats));
        } catch (Exception outer) {
            System.err.println("CRITICAL DASHBOARD ERROR: " + outer.getMessage());
            outer.printStackTrace();
            return ResponseEntity.status(500).body(ApiResponse.error("Failed to load dashboard: " + outer.getMessage()));
        }
    }

    @GetMapping("/revenue")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRevenue(@RequestParam(defaultValue = "daily") String period) {
        List<Order> orders = orderRepository.findAll();
        Map<String, Object> response = new HashMap<>();
        
        List<Map<String, Object>> revenueList = orders.stream()
                .limit(10)
                .map(o -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("date", o.getCreatedAt().toString().substring(0, 10));
                    m.put("revenue", o.getTotalAmount());
                    m.put("orderCount", 1);
                    return m;
                })
                .collect(Collectors.toList());
        
        response.put("revenue", revenueList);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/top-products")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTopProducts() {
        Map<String, Object> response = new HashMap<>();
        response.put("products", productRepository.findAll(PageRequest.of(0, 5)).getContent());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/order-status-distribution")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOrderStatusDistribution() {
        Map<String, Object> response = new HashMap<>();
        Map<OrderStatus, Long> distributionMap = orderRepository.findAll().stream()
                .collect(Collectors.groupingBy(Order::getOrderStatus, Collectors.counting()));
        
        List<Map<String, Object>> distributionList = distributionMap.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("status", e.getKey().toString());
                    m.put("count", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());

        response.put("distribution", distributionList);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/recent-orders")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRecentOrders() {
        Map<String, Object> response = new HashMap<>();
        response.put("orders", orderRepository.findAll(PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/recent-users")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRecentUsers() {
        Map<String, Object> response = new HashMap<>();
        response.put("users", userRepository.findAll(PageRequest.of(0, 5)).getContent());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<Page<com.fashionstore.model.User>>> getAllUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction) {
        // Simple pagination for now
        PageRequest pageRequest = PageRequest.of(page - 1, size, 
                direction.equalsIgnoreCase("ASC") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending());
        return ResponseEntity.ok(ApiResponse.success(userRepository.findAll(pageRequest)));
    }


    @GetMapping("/pending-reviews")
    public ResponseEntity<ApiResponse<List<com.fashionstore.model.Review>>> getPendingReviews() {
        return ResponseEntity.ok(ApiResponse.success(reviewRepository.findByIsApprovedFalse()));
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<User>> updateUserStatus(
            @PathVariable String id,
            @RequestBody Map<String, Boolean> request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (request.containsKey("isActive")) {
            user.setIsActive(request.get("isActive"));
        }
        user.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(ApiResponse.success(userRepository.save(user), "Updated status"));
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<ApiResponse<User>> updateUserRole(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        String roleStr = request.get("role");
        if (roleStr != null) {
            user.setRole(Role.valueOf(roleStr));
        }
        user.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(ApiResponse.success(userRepository.save(user), "Updated role"));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<ApiResponse<User>> updateUserAdmin(
            @PathVariable String id,
            @RequestBody User request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setName(request.getName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(ApiResponse.success(userRepository.save(user), "Updated user"));
    }

    @PutMapping("/users/{id}/password")
    public ResponseEntity<ApiResponse<Void>> updateUserPasswordAdmin(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        String password = request.get("password");
        if (password != null && !password.isEmpty()) {
            user.setPassword(passwordEncoder.encode(password));
        }
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success(null, "Updated password"));
    }
}
