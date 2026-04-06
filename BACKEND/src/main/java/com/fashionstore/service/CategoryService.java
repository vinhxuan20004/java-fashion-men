package com.fashionstore.service;

import com.fashionstore.dto.request.CategoryRequest;
import com.fashionstore.dto.response.CategoryResponse;
import java.util.List;

public interface CategoryService {
    CategoryResponse create(CategoryRequest request);
    CategoryResponse update(String id, CategoryRequest request);
    void delete(String id);
    CategoryResponse getById(String id);
    List<CategoryResponse> getAll();
}
