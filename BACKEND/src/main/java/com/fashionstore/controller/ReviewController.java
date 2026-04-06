package com.fashionstore.controller;

import com.fashionstore.dto.request.ReviewRequest;
import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.dto.response.ReviewResponse;
import com.fashionstore.service.ReviewService;
import com.fashionstore.utils.PaginationUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getAllReviews(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10", name = "limit") int limit,
            @RequestParam(required = false) Boolean isApproved) {
        Pageable pageable = PaginationUtil.getPageable(page, limit, "createdAt", "DESC");
        return ResponseEntity.ok(ApiResponse.success(reviewService.getAllReviews(isApproved, pageable)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReviewResponse>> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.create(userDetails.getUsername(), request), "Đã gửi đánh giá"));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getProductReviews(
            @PathVariable String productId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PaginationUtil.getPageable(page, size, "createdAt", "DESC");
        return ResponseEntity.ok(ApiResponse.success(reviewService.getProductReviews(productId, pageable)));
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> approve(@PathVariable String id) {
        reviewService.approve(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã duyệt đánh giá"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        reviewService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa đánh giá"));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> getMyReviews(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getMyReviews(userDetails.getUsername())));
    }
}
