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
@Document(collection = "vouchers")
public class Voucher {
    @Id
    private String id;

    @Indexed(unique = true, name = "code_1")
    private String code;

    public enum Type { PERCENT, PERCENTAGE, FIXED }
    private Type type;

    private Double value;

    @org.springframework.data.mongodb.core.mapping.Field("minOrderAmount")
    private Double minOrderValue;

    private Double maxDiscount;

    @org.springframework.data.mongodb.core.mapping.Field("maxUsage")
    private Integer usageLimit;

    private Integer usedCount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Boolean isActive;
}
