package com.fashionstore.controller;

import com.fashionstore.dto.request.VoucherRequest;
import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.dto.response.VoucherResponse;
import com.fashionstore.model.Voucher;
import com.fashionstore.service.VoucherService;
import com.fashionstore.utils.PaginationUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/vouchers")
@RequiredArgsConstructor
public class VoucherController {
    private final VoucherService voucherService;

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> getActive() {
        // Implementation for active vouchers (not modified for now as frontend uses getAll for admin)
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<Voucher>> validate(@RequestBody Map<String, Object> request) {
        String code = (String) request.get("code");
        double orderAmount = Double.parseDouble(request.get("orderAmount").toString());
        return ResponseEntity.ok(ApiResponse.success(voucherService.validate(code, orderAmount)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAll(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        try {
            Pageable pageable = PaginationUtil.getPageable(page, limit, sortBy, direction);
            return ResponseEntity.ok(ApiResponse.success(voucherService.getAll(pageable, search)));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(ApiResponse.error("Lỗi tải danh sách voucher: " + e.getMessage()));
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VoucherResponse>> create(@Valid @RequestBody VoucherRequest request) {
        return ResponseEntity.ok(ApiResponse.success(voucherService.create(request), "Tạo mã giảm giá thành công"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VoucherResponse>> update(@PathVariable String id, @Valid @RequestBody VoucherRequest request) {
        return ResponseEntity.ok(ApiResponse.success(voucherService.update(id, request), "Cập nhật mã giảm giá thành công"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        voucherService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa mã giảm giá thành công"));
    }
}
