package com.fashionstore.service;

import com.fashionstore.dto.request.MessageRequest;
import com.fashionstore.model.Message;
import java.util.List;

public interface MessageService {
    Message create(MessageRequest request);
    void updateStatus(String id, Message.Status status);
    Message reply(String id, String replyContent);
    void delete(String id);
    List<Message> getAll();
    List<Message> getByEmail(String email);
    java.util.Map<String, Object> getConversations();
    java.util.Map<String, Object> getConversationHistory(String email);
    com.fashionstore.dto.response.MessageResponse adminSend(String email, String message);
}
