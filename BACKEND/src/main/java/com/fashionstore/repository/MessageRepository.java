package com.fashionstore.repository;

import com.fashionstore.model.Message;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {
    List<Message> findByEmail(String email);
    List<Message> findByEmailOrderByCreatedAtAsc(String email);
    List<Message> findByStatus(Message.Status status);
}
