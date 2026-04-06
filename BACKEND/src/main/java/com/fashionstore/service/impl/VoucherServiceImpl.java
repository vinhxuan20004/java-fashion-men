package com.fashionstore.service.impl;

import com.fashionstore.dto.request.VoucherRequest;
import com.fashionstore.dto.response.VoucherResponse;
import com.fashionstore.model.Voucher;
import com.fashionstore.repository.VoucherRepository;
import com.fashionstore.service.VoucherService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VoucherServiceImpl implements VoucherService {
    private final VoucherRepository voucherRepository;
    private final ModelMapper modelMapper;

    @Override
    public VoucherResponse create(VoucherRequest request) {
        if (voucherRepository.existsByCode(request.getCode())) {
            throw new RuntimeException("Voucher code already exists");
        }
        Voucher voucher = modelMapper.map(request, Voucher.class);
        voucher.setUsedCount(0);
        voucher = voucherRepository.save(voucher);
        return modelMapper.map(voucher, VoucherResponse.class);
    }

    @Override
    public VoucherResponse update(String id, VoucherRequest request) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Voucher not found"));
        modelMapper.map(request, voucher);
        voucher.setId(id);
        voucher = voucherRepository.save(voucher);
        return modelMapper.map(voucher, VoucherResponse.class);
    }

    @Override
    public void delete(String id) {
        voucherRepository.deleteById(id);
    }

    @Override
    public VoucherResponse getById(String id) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Voucher not found"));
        return modelMapper.map(voucher, VoucherResponse.class);
    }

    @Override
    public VoucherResponse getByCode(String code) {
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Voucher not found"));
        return modelMapper.map(voucher, VoucherResponse.class);
    }

    @Override
    public Map<String, Object> getAll(Pageable pageable, String search) {
        Page<Voucher> voucherPage;
        if (search != null && !search.isEmpty()) {
            voucherPage = voucherRepository.findByCodeContainingIgnoreCase(search, pageable);
        } else {
            voucherPage = voucherRepository.findAll(pageable);
        }

        List<VoucherResponse> vouchers = voucherPage.getContent().stream()
                .map(v -> modelMapper.map(v, VoucherResponse.class))
                .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("vouchers", vouchers);
        Map<String, Object> pagination = new HashMap<>();
        pagination.put("total", voucherPage.getTotalElements());
        pagination.put("totalPages", voucherPage.getTotalPages());
        pagination.put("currentPage", voucherPage.getNumber() + 1);
        pagination.put("pageSize", voucherPage.getSize());
        response.put("pagination", pagination);

        return response;
    }

    @Override
    public Voucher validate(String code, double orderAmount) {
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Mã giảm giá không tồn tại"));

        if (voucher.getIsActive() != null && !voucher.getIsActive()) {
            throw new RuntimeException("Mã giảm giá không còn hoạt động");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(voucher.getStartDate()) || now.isAfter(voucher.getEndDate())) {
            throw new RuntimeException("Mã giảm giá đã hết hạn hoặc chưa đến thời gian áp dụng");
        }

        int usedCount = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
        int usageLimit = voucher.getUsageLimit() != null ? voucher.getUsageLimit() : Integer.MAX_VALUE;
        if (usedCount >= usageLimit) {
            throw new RuntimeException("Mã giảm giá đã hết lượt sử dụng");
        }

        double minOrderValue = voucher.getMinOrderValue() != null ? voucher.getMinOrderValue() : 0;
        if (orderAmount < minOrderValue) {
            throw new RuntimeException("Đơn hàng chưa đạt giá trị tối thiểu " + minOrderValue);
        }

        return voucher;
    }
}
