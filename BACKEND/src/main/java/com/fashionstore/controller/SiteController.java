package com.fashionstore.controller;

import com.fashionstore.dto.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/settings")
@RequiredArgsConstructor
public class SiteController {
    private final com.fashionstore.repository.SettingRepository settingRepository;

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPublicSettings() {
        Map<String, Object> settings = new HashMap<>();
        
        // 1. Fetch Payment Methods Status
        settingRepository.findByKey("payment_methods_status").ifPresentOrElse(
            s -> settings.put("payment_methods_status", s.getValue()),
            () -> {
                Map<String, Boolean> defaultStatus = new HashMap<>();
                defaultStatus.put("cod", true);
                defaultStatus.put("bankTransfer", true);
                defaultStatus.put("vnpay", false);
                defaultStatus.put("momo", false);
                settings.put("payment_methods_status", defaultStatus);
            }
        );
        
        // 2. Fetch Bank Transfer Info
        settingRepository.findByKey("payment_bank_transfer").ifPresentOrElse(
            s -> settings.put("payment_bank_transfer", s.getValue()),
            () -> {
                Map<String, String> defaultBank = new HashMap<>();
                defaultBank.put("bankName", "MB BANK");
                defaultBank.put("accountNo", "0123456789");
                defaultBank.put("accountName", "FASHION STORE");
                settings.put("payment_bank_transfer", defaultBank);
            }
        );
        
        Map<String, Object> data = new HashMap<>();
        data.put("settings", settings);
        
        return ResponseEntity.ok(ApiResponse.success(data));
    }
}
