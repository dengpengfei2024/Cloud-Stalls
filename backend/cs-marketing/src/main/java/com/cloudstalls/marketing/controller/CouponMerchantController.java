package com.cloudstalls.marketing.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.marketing.dto.CouponSaveRequest;
import com.cloudstalls.marketing.dto.CouponVO;
import com.cloudstalls.marketing.service.CouponService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "商户端-优惠券")
@RestController
@RequestMapping("/api/v1/merchant/coupons")
@RequiredArgsConstructor
public class CouponMerchantController {

    private final CouponService couponService;

    @GetMapping
    public Result<List<CouponVO>> list() {
        return Result.ok(couponService.merchantCoupons(UserContext.getUserId()));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody CouponSaveRequest request) {
        return Result.ok(couponService.create(UserContext.getUserId(), request));
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        couponService.changeStatus(UserContext.getUserId(), id, status);
        return Result.ok();
    }
}