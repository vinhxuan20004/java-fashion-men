package com.fashionstore.service.impl;

import com.fashionstore.dto.request.ReviewRequest;
import com.fashionstore.dto.response.ReviewResponse;
import com.fashionstore.model.Review;
import com.fashionstore.model.User;
import com.fashionstore.repository.ProductRepository;
import com.fashionstore.repository.ReviewRepository;
import com.fashionstore.repository.UserRepository;
import com.fashionstore.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ModelMapper modelMapper;

    @Override
    public ReviewResponse create(String userId, ReviewRequest request) {
        Review review = Review.builder()
                .userId(userId)
                .productId(request.getProductId())
                .orderId(request.getOrderId())
                .rating(request.getRating())
                .comment(request.getComment())
                .isApproved(false) // Needs admin approval by default
                .build();

        review = reviewRepository.save(review);
        return modelMapper.map(review, ReviewResponse.class);
    }

    @Override
    public Page<ReviewResponse> getProductReviews(String productId, Pageable pageable) {
        return reviewRepository.findByProductIdAndIsApprovedTrue(productId, pageable)
                .map(r -> {
                    ReviewResponse resp = modelMapper.map(r, ReviewResponse.class);
                    if (r.getUserId() != null) {
                        userRepository.findById(r.getUserId()).ifPresent(u -> resp.setUserName(u.getName()));
                    }
                    if (r.getProductId() != null) {
                        productRepository.findById(r.getProductId()).ifPresent(p -> resp.setProductName(p.getName()));
                    }
                    return resp;
                });
    }

    @Override
    public Page<ReviewResponse> getAllReviews(Boolean isApproved, Pageable pageable) {
        try {
            Page<Review> reviews;
            if (isApproved != null) {
                reviews = reviewRepository.findByIsApproved(isApproved, pageable);
            } else {
                reviews = reviewRepository.findAll(pageable);
            }

            return reviews.map(r -> {
                try {
                    ReviewResponse resp = modelMapper.map(r, ReviewResponse.class);
                    if (r.getUserId() != null) {
                        userRepository.findById(r.getUserId()).ifPresent(u -> resp.setUserName(u.getName()));
                    }
                    if (r.getProductId() != null) {
                        productRepository.findById(r.getProductId()).ifPresent(p -> resp.setProductName(p.getName()));
                    }
                    return resp;
                } catch (Exception e) {
                    System.err.println("Mapping error for review id " + r.getId() + ": " + e.getMessage());
                    return modelMapper.map(r, ReviewResponse.class);
                }
            });
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR in getAllReviews: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Override
    public void approve(String id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Review not found"));
        review.setApproved(true);
        reviewRepository.save(review);
    }

    @Override
    public void delete(String id) {
        reviewRepository.deleteById(id);
    }

    @Override
    public List<ReviewResponse> getMyReviews(String userId) {
        return reviewRepository.findByUserId(userId).stream()
                .map(r -> {
                    ReviewResponse resp = modelMapper.map(r, ReviewResponse.class);
                    if (r.getProductId() != null) {
                        productRepository.findById(r.getProductId()).ifPresent(p -> resp.setProductName(p.getName()));
                    }
                    return resp;
                })
                .collect(Collectors.toList());
    }
}
