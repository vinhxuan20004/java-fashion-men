package com.fashionstore.controller;

import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.model.Product;
import com.fashionstore.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Stream;

/**
 * Admin-only endpoint to link existing image files in uploads/products/
 * to their matching MongoDB product documents.
 *
 * Call: POST /api/admin/fix-product-images
 */
@Slf4j
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class ImageMigrationController {

    private final ProductRepository productRepository;

    /** Directories to scan for images, in priority order */
    private static final List<String> SCAN_DIRS = List.of(
            "src/main/resources/static/uploads/products",
            "uploads/products"
    );

    @PostMapping("/fix-product-images")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> fixProductImages() {

        // 1. Collect all available image files
        Map<String, String> slugToUrl = new LinkedHashMap<>();
        for (String dir : SCAN_DIRS) {
            Path dirPath = Paths.get(dir);
            if (!Files.isDirectory(dirPath)) continue;
            try (Stream<Path> files = Files.list(dirPath)) {
                files.filter(p -> {
                    String n = p.getFileName().toString().toLowerCase();
                    return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp");
                }).forEach(p -> {
                    String filename = p.getFileName().toString();
                    // Build slug from filename: strip extension, replace _ with -
                    String slug = filename.substring(0, filename.lastIndexOf('.'))
                            .toLowerCase()
                            .replace('_', '-');
                    String url = "/uploads/products/" + filename;
                    slugToUrl.put(slug, url);
                    // also put original filename key (without extension) in case slug differs
                    slugToUrl.put(filename.substring(0, filename.lastIndexOf('.')).toLowerCase(), url);
                });
            } catch (IOException e) {
                log.warn("[ImageMigration] Failed to scan {}: {}", dir, e.getMessage());
            }
        }

        log.info("[ImageMigration] Found {} image files", slugToUrl.size() / 2);

        // 2. Fetch all products and try to match
        List<Product> allProducts = productRepository.findAll();
        int updated = 0;
        int skipped = 0;
        List<String> updatedNames = new ArrayList<>();
        List<String> noMatch = new ArrayList<>();

        for (Product product : allProducts) {
            // Skip products that already have valid local images
            List<String> currentImages = product.getImages();
            boolean hasValidImage = currentImages != null && !currentImages.isEmpty()
                    && currentImages.stream().anyMatch(img -> img != null && img.startsWith("/uploads/"));
            if (hasValidImage) {
                skipped++;
                continue;
            }

            // Try matching by slug
            String imageUrl = null;
            if (product.getSlug() != null) {
                imageUrl = slugToUrl.get(product.getSlug());
            }
            // Fallback: try product name converted to slug format
            if (imageUrl == null && product.getName() != null) {
                String nameSlug = product.getName().toLowerCase()
                        .replaceAll("[^a-z0-9 ]", "")
                        .trim()
                        .replace(' ', '-');
                imageUrl = slugToUrl.get(nameSlug);
            }
            // Fallback: try partial match (slug contains the image name)
            if (imageUrl == null && product.getSlug() != null) {
                final String productSlug = product.getSlug();
                imageUrl = slugToUrl.entrySet().stream()
                        .filter(e -> productSlug.contains(e.getKey()) || e.getKey().contains(productSlug))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .orElse(null);
            }

            if (imageUrl != null) {
                product.setImages(List.of(imageUrl));
                productRepository.save(product);
                updated++;
                updatedNames.add(product.getName() + " → " + imageUrl);
                log.info("[ImageMigration] Updated '{}' with image: {}", product.getName(), imageUrl);
            } else {
                noMatch.add(product.getName() + " (slug: " + product.getSlug() + ")");
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scannedImages", slugToUrl.values().stream().distinct().count());
        result.put("totalProducts", allProducts.size());
        result.put("updated", updated);
        result.put("skipped", skipped);
        result.put("noMatch", noMatch.size());
        result.put("updatedProducts", updatedNames);
        result.put("noMatchProducts", noMatch);

        log.info("[ImageMigration] Done: {} updated, {} skipped, {} noMatch", updated, skipped, noMatch.size());
        return ApiResponse.success(result, "Migration hoàn thành");
    }
}
