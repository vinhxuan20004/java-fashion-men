package com.fashionstore.dto.response;

import com.fashionstore.model.Voucher;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VoucherResponse {
    private String id;
    private String code;
    private Voucher.Type type;
    private double value;
    private double minOrderValue;
    private double maxDiscount;
    private int usageLimit;
    private int usedCount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private boolean isActive;
}
