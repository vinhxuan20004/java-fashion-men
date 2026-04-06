package com.fashionstore.service.impl;

import com.fashionstore.dto.request.ProductRequest;
import com.fashionstore.dto.response.ProductResponse;
import com.fashionstore.model.Product;
import com.fashionstore.repository.ProductRepository;
import com.fashionstore.service.CloudinaryService;
import com.fashionstore.service.ProductService;
import com.fashionstore.utils.SlugUtil;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final CloudinaryService cloudinaryService;
    private final ModelMapper modelMapper;
    private final MongoTemplate mongoTemplate;

    @Override
    public ProductResponse create(ProductRequest request) {
        String slug = SlugUtil.toSlug(request.getName());
        if (productRepository.existsBySlug(slug)) {
            slug = slug + "-" + System.currentTimeMillis() % 1000;
        }

        Product product = modelMapper.map(request, Product.class);
        product.setSlug(slug);

        product = productRepository.save(product);
        return modelMapper.map(product, ProductResponse.class);
    }

    @Override
    public ProductResponse update(String id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        modelMapper.map(request, product);
        product.setId(id);
        
        product = productRepository.save(product);
        return modelMapper.map(product, ProductResponse.class);
    }

    @Override
    public void delete(String id) {
        productRepository.deleteById(id);
    }

    @Override
    public ProductResponse getById(String id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Sản phẩm không tồn tại"));
        return modelMapper.map(product, ProductResponse.class);
    }

    @Override
    public ProductResponse getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        return modelMapper.map(product, ProductResponse.class);
    }

    @Override
    public Page<ProductResponse> getAll(Pageable pageable, String categoryId, String query, Double minPrice, Double maxPrice, String size, String color) {
        List<Criteria> criteriaList = new ArrayList<>();

        // Search Query (Name or Description)
        if (query != null && !query.trim().isEmpty()) {
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("name").regex(query, "i"),
                    Criteria.where("description").regex(query, "i")
            ));
        }

        // Category Filter
        if (categoryId != null && !categoryId.trim().isEmpty()) {
            criteriaList.add(Criteria.where("categoryId").is(categoryId));
        }

        // Price Range Filter
        if (minPrice != null || maxPrice != null) {
            Criteria priceCriteria = Criteria.where("price");
            if (minPrice != null) priceCriteria.gte(minPrice);
            if (maxPrice != null) priceCriteria.lte(maxPrice);
            criteriaList.add(priceCriteria);
        }

        // Variant filters (Size/Color)
        if (size != null && !size.trim().isEmpty()) {
            criteriaList.add(Criteria.where("variants.size").is(size));
        }
        if (color != null && !color.trim().isEmpty()) {
            criteriaList.add(Criteria.where("variants.color").is(color));
        }

        // Create queries
        Query countQuery = new Query();
        Query searchQuery = new Query();

        if (!criteriaList.isEmpty()) {
            Criteria combinedCriteria = new Criteria().andOperator(criteriaList.toArray(new Criteria[0]));
            countQuery.addCriteria(combinedCriteria);
            searchQuery.addCriteria(combinedCriteria);
        }

        long total = mongoTemplate.count(countQuery, Product.class);
        searchQuery.with(pageable);
        List<Product> products = mongoTemplate.find(searchQuery, Product.class);

        List<ProductResponse> content = products.stream()
                .map(p -> modelMapper.map(p, ProductResponse.class))
                .collect(Collectors.toList());

        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public List<ProductResponse> getFeatured() {
        return productRepository.findByIsFeaturedTrue().stream()
                .map(p -> modelMapper.map(p, ProductResponse.class))
                .collect(Collectors.toList());
    }

    @Override
    public ProductResponse uploadImages(String id, MultipartFile[] files) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        List<String> images = product.getImages();
        if (images == null) images = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                Map<String, Object> uploadResult = cloudinaryService.upload(file, "fashion-store/products");
                Object url = uploadResult.get("secure_url");
                if (url != null) images.add(url.toString());
            } catch (IOException e) {
                throw new RuntimeException("Image upload failed: " + e.getMessage());
            }
        }

        product.setImages(images);
        product = productRepository.save(product);
        return modelMapper.map(product, ProductResponse.class);
    }

    @Override
    public ProductResponse deleteImage(String id, String imageUrl) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (product.getImages() != null && product.getImages().contains(imageUrl)) {
            try {
                String publicId = cloudinaryService.extractPublicId(imageUrl);
                cloudinaryService.delete(publicId);
                product.getImages().remove(imageUrl);
                productRepository.save(product);
            } catch (IOException e) {
                throw new RuntimeException("Image deletion failed: " + e.getMessage());
            }
        }

        return modelMapper.map(product, ProductResponse.class);
    }
}
