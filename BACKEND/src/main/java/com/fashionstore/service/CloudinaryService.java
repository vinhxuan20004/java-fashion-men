package com.fashionstore.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Local file storage service — replaces Cloudinary since API keys are not configured.
 * Images are saved to src/main/resources/static/uploads/{folder}/
 * and served via Spring's static resource handler at /uploads/{folder}/{filename}
 */
@Slf4j
@Service
public class CloudinaryService {

    @Value("${app.upload.dir:src/main/resources/static/uploads}")
    private String uploadDir;

    public Map<String, Object> upload(MultipartFile file, String folder) throws IOException {
        // Build destination directory
        String subFolder = folder.replace("fashion-store/", "").replace("fashion-store", "");
        if (subFolder.isEmpty()) subFolder = "products";

        Path destDir = Paths.get(uploadDir, subFolder);
        Files.createDirectories(destDir);

        // Generate unique filename
        String originalName = file.getOriginalFilename();
        String ext = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf('.'))
                : ".jpg";
        String filename = UUID.randomUUID().toString().replace("-", "") + "-" + System.currentTimeMillis() + ext;

        // Save file
        Path dest = destDir.resolve(filename);
        Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);

        // Return a map compatible with the old Cloudinary result shape
        String publicId = subFolder + "/" + filename;
        String secureUrl = "/uploads/" + subFolder + "/" + filename;

        Map<String, Object> result = new HashMap<>();
        result.put("public_id", publicId);
        result.put("secure_url", secureUrl);
        result.put("url", secureUrl);

        log.info("[Upload] Saved image to: {} -> URL: {}", dest.toAbsolutePath(), secureUrl);
        return result;
    }

    public Map<String, Object> delete(String publicId) throws IOException {
        if (publicId == null || publicId.isBlank()) return Map.of();
        try {
            // publicId is like "products/filename.jpg"
            Path target = Paths.get(uploadDir, publicId);
            Files.deleteIfExists(target);
            log.info("[Upload] Deleted image: {}", target.toAbsolutePath());
        } catch (Exception e) {
            log.warn("[Upload] Could not delete image {}: {}", publicId, e.getMessage());
        }
        return Map.of("result", "ok");
    }

    public String extractPublicId(String url) {
        if (url == null) return null;
        // For local URLs like /uploads/products/filename.jpg
        // Return "products/filename.jpg" as publicId
        if (url.startsWith("/uploads/")) {
            return url.substring("/uploads/".length());
        }
        // Legacy Cloudinary URL fallback
        if (url.contains("upload/")) {
            String temp = url.split("upload/")[1];
            String withVersion = temp.substring(temp.indexOf("/") + 1);
            return withVersion.substring(0, withVersion.lastIndexOf("."));
        }
        return url;
    }
}
