package com.fashionstore.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "settings")
public class Setting {
    @Id
    private String id;

    @Indexed(unique = true, name = "key_1")
    private String key;

    private Object value;
    private String description;
    private String group;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
