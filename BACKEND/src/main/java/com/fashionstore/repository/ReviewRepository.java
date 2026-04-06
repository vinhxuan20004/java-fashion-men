package com.fashionstore.repository;

import com.fashionstore.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface ReviewRepository extends MongoRepository<Review, String> {
    Page<Review> findByProductIdAndIsApprovedTrue(String productId, Pageable pageable);
    List<Review> findByUserId(String userId);
    List<Review> findByProductId(String productId);
    List<Review> findByIsApprovedFalse();
    @org.springframework.data.mongodb.repository.Query("{ 'isApproved': ?0 }")
    Page<Review> findByIsApproved(Boolean isApproved, Pageable pageable);
}
