package com.fashionstore.service;

import com.fashionstore.dto.request.VoucherRequest;
import com.fashionstore.dto.response.VoucherResponse;
import com.fashionstore.model.Voucher;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Map;

public interface VoucherService {
    VoucherResponse create(VoucherRequest request);
    VoucherResponse update(String id, VoucherRequest request);
    void delete(String id);
    VoucherResponse getById(String id);
    VoucherResponse getByCode(String code);
    Map<String, Object> getAll(Pageable pageable, String search);
    Voucher validate(String code, double orderAmount);
}
