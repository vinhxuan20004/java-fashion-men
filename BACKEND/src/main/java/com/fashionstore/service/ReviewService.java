package com.fashionstore.service;

import com.fashionstore.dto.request.ReviewRequest;
import com.fashionstore.dto.response.ReviewResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface ReviewService {
    ReviewResponse create(String userId, ReviewRequest request);
    Page<ReviewResponse> getProductReviews(String productId, Pageable pageable);
    Page<ReviewResponse> getAllReviews(Boolean isApproved, Pageable pageable);
    void approve(String id);
    void delete(String id);
    List<ReviewResponse> getMyReviews(String userId);
}
