package com.fashionstore.dto.request;

import com.fashionstore.model.Voucher;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VoucherRequest {
    @NotBlank(message = "Voucher code is required")
    private String code;

    @NotNull(message = "Voucher type is required")
    private Voucher.Type type;

    @Min(value = 0, message = "Value must be positive")
    private double value;

    private double minOrderValue;
    private double maxDiscount;
    private int usageLimit;

    @NotNull(message = "Start date is required")
    private LocalDateTime startDate;

    @NotNull(message = "End date is required")
    @Future(message = "End date must be in the future")
    private LocalDateTime endDate;

    private boolean isActive;
}
