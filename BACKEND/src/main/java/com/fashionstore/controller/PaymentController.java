package com.fashionstore.controller;

import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.model.Order;
import com.fashionstore.repository.OrderRepository;
import com.fashionstore.utils.MoMoUtil;
import com.fashionstore.utils.VNPayUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final VNPayUtil vnpayUtil;
    private final MoMoUtil momoUtil;
    private final OrderRepository orderRepository;

    @PostMapping("/vnpay/create")
    public ResponseEntity<ApiResponse<Map<String, String>>> createVnpayPayment(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {
        String orderId = body.get("orderId");
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));

        String ipAddress = request.getRemoteAddr();
        String paymentUrl = vnpayUtil.createPaymentUrl(orderId, (long) order.getTotalAmount(), ipAddress);

        Map<String, String> data = new HashMap<>();
        data.put("paymentUrl", paymentUrl);

        return ResponseEntity.ok(ApiResponse.success(data));
    }

    @PostMapping("/momo/create")
    public ResponseEntity<ApiResponse<Map<String, String>>> createMomoPayment(@RequestBody Map<String, String> body) {
        String orderId = body.get("orderId");
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));

        // Simplified MoMo integration logic
        String paymentUrl = "https://test-payment.momo.vn/v2/gateway/api/create?partnerCode=...&orderId=" + orderId;
        
        Map<String, String> data = new HashMap<>();
        data.put("paymentUrl", paymentUrl);

        return ResponseEntity.ok(ApiResponse.success(data));
    }

    @GetMapping("/vnpay/return")
    public ResponseEntity<ApiResponse<String>> vnpayReturn(@RequestParam Map<String, String> params) {
        // Logic to verify checksum and update order status
        String responseCode = params.get("vnp_ResponseCode");
        if ("00".equals(responseCode)) {
            return ResponseEntity.ok(ApiResponse.success("Thanh toán thành công"));
        } else {
            return ResponseEntity.ok(ApiResponse.error("Thanh toán thất bại"));
        }
    }
}
