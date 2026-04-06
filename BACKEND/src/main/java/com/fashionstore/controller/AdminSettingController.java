package com.fashionstore.controller;

import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.model.Setting;
import com.fashionstore.service.SettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/settings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSettingController {
    private final SettingService settingService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Setting>>> getSettings(@RequestParam(required = false) String group) {
        if (group != null) {
            return ResponseEntity.ok(ApiResponse.success(settingService.getByGroup(group)));
        }
        return ResponseEntity.ok(ApiResponse.success(settingService.getAll()));
    }

    @PatchMapping
    public ResponseEntity<ApiResponse<Void>> updateSettings(@RequestBody Map<String, List<Setting>> request) {
        List<Setting> settings = request.get("settings");
        if (settings != null) {
            settingService.updateBulk(settings);
            return ResponseEntity.ok(ApiResponse.success(null, "Settings updated successfully"));
        }
        return ResponseEntity.badRequest().body(ApiResponse.error("Missing settings in request body"));
    }
}
