package com.fashionstore.controller;

import com.fashionstore.dto.request.MessageRequest;
import com.fashionstore.dto.response.ApiResponse;
import com.fashionstore.model.Message;
import com.fashionstore.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
public class MessageController {
    private final MessageService messageService;

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<Message>>> getMyMessages(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.ok(ApiResponse.success(List.of()));
        }
        return ResponseEntity.ok(ApiResponse.success(messageService.getByEmail(authentication.getName())));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Message>> create(@Valid @RequestBody MessageRequest request) {
        return ResponseEntity.ok(ApiResponse.success(messageService.create(request), "Đã gửi tin nhắn liên hệ"));
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<Message>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(messageService.getAll()));
    }

    @PatchMapping("/admin/{id}/reply")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<com.fashionstore.dto.response.MessageResponse>> reply(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        String replyContent = body.containsKey("message") ? body.get("message") : body.get("replyContent");
        Message updated = messageService.reply(id, replyContent);

        // Map to MessageResponse for front-end
        com.fashionstore.dto.response.MessageResponse response = com.fashionstore.dto.response.MessageResponse.builder()
                .id(updated.getId())
                .name(updated.getName())
                .email(updated.getEmail())
                .message(updated.getMessage())
                .status(updated.getStatus().name())
                .createdAt(updated.getCreatedAt())
                .reply(com.fashionstore.dto.response.MessageResponse.MessageReplyDetail.builder()
                        .message(updated.getReplyContent())
                        .repliedAt(updated.getUpdatedAt())
                        .build())
                .build();

        return ResponseEntity.ok(ApiResponse.success(response, "Đã phản hồi tin nhắn"));
    }

    @PatchMapping("/admin/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        messageService.updateStatus(id, Message.Status.valueOf((String) body.get("status")));
        return ResponseEntity.ok(ApiResponse.success(null, "Cập nhật trạng thái thành công"));
    }

    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        messageService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa tin nhắn"));
    }

    @PostMapping("/admin/send")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<com.fashionstore.dto.response.MessageResponse>> adminSend(
            @RequestBody Map<String, String> body) {
        String email = body.get("email");
        String message = body.get("message");
        if (email == null || email.isBlank() || message == null || message.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("email và message không được để trống"));
        }
        com.fashionstore.dto.response.MessageResponse response = messageService.adminSend(email, message);
        return ResponseEntity.ok(ApiResponse.success(response, "Đã gửi tin nhắn"));
    }

    @GetMapping("/admin/conversations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> getConversations(org.springframework.security.core.Authentication authentication) {
        System.out.println("[API] Admin " + (authentication != null ? authentication.getName() : "Unknown") + " is fetching conversations");
        return ResponseEntity.ok(ApiResponse.success(messageService.getConversations()));
    }

    @GetMapping("/admin/conversation/{email}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> getConversationHistory(@PathVariable String email) {
        return ResponseEntity.ok(ApiResponse.success(messageService.getConversationHistory(email)));
    }
}
