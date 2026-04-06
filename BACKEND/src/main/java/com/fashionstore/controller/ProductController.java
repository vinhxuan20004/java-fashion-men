package com.fashionstore.controller;

import com.fashionstore.dto.request.ProductRequest;
import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.dto.response.ProductResponse;
import com.fashionstore.service.ProductService;
import com.fashionstore.utils.PaginationUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getAll(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) String productSize,
            @RequestParam(required = false) String color) {
        System.out.println("[Antigravity] Product Filter - Query: " + query + ", Category: " + categoryId + ", Price: " + minPrice + "-" + maxPrice + ", Size: " + productSize + ", Color: " + color);
        Pageable pageable = PaginationUtil.getPageable(page, size, sortBy, direction);
        return ResponseEntity.ok(ApiResponse.success(productService.getAll(pageable, categoryId, query, minPrice, maxPrice, productSize, color)));
    }

    @GetMapping("/featured")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getFeatured() {
        return ResponseEntity.ok(ApiResponse.success(productService.getFeatured()));
    }

    @GetMapping({"/{idOrSlug}", "/{idOrSlug}/edit"})
    public ResponseEntity<ApiResponse<ProductResponse>> getOne(@PathVariable String idOrSlug) {
        // If it's a 24-character hex string, treat it as an ID
        if (idOrSlug.matches("^[0-9a-fA-F]{24}$")) {
            return ResponseEntity.ok(ApiResponse.success(productService.getById(idOrSlug)));
        }
        // Otherwise, treat it as a slug
        return ResponseEntity.ok(ApiResponse.success(productService.getBySlug(idOrSlug)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success(productService.create(request), "Tạo sản phẩm thành công"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> update(@PathVariable String id, @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success(productService.update(id, request), "Cập nhật sản phẩm thành công"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        productService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa sản phẩm thành công"));
    }

    @PostMapping("/{id}/images")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> uploadImages(
            @PathVariable String id,
            @RequestParam("images") MultipartFile[] files) {
        return ResponseEntity.ok(ApiResponse.success(productService.uploadImages(id, files), "Upload ảnh thành công"));
    }

    @DeleteMapping("/{id}/images")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> deleteImage(
            @PathVariable String id,
            @RequestBody String imageUrl) {
        return ResponseEntity.ok(ApiResponse.success(productService.deleteImage(id, imageUrl), "Xóa ảnh thành công"));
    }

    @PostMapping("/{id}/images/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProductResponse>> deleteImageFromUrl(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(productService.deleteImage(id, body.get("imageUrl")), "Xóa ảnh thành công"));
    }
}
