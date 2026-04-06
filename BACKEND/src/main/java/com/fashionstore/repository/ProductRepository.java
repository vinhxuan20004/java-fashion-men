package com.fashionstore.repository;

import com.fashionstore.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends MongoRepository<Product, String> {
    Optional<Product> findBySlug(String slug);
    boolean existsBySlug(String slug);
    Page<Product> findByCategoryId(String categoryId, Pageable pageable);
    List<Product> findByIsFeaturedTrue();
    Page<Product> findByIsActiveTrue(Pageable pageable);
}
