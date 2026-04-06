package com.fashionstore.service;

import com.fashionstore.dto.request.ProductRequest;
import com.fashionstore.dto.response.ProductResponse;
import com.fashionstore.dto.response.ApiResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ProductService {
    ProductResponse create(ProductRequest request);
    ProductResponse update(String id, ProductRequest request);
    void delete(String id);
    ProductResponse getById(String id);
    ProductResponse getBySlug(String slug);
    Page<ProductResponse> getAll(Pageable pageable, String categoryId, String query, Double minPrice, Double maxPrice, String size, String color);
    List<ProductResponse> getFeatured();
    ProductResponse uploadImages(String id, MultipartFile[] files);
    ProductResponse deleteImage(String id, String imageUrl);
}
