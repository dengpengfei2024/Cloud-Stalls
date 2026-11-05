package com.cloudstalls.marketing.controller;

import com.cloudstalls.api.dto.CouponLockRequest;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.marketing.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * 内部接口：交易服务下单锁券
 */
@RestController
@RequestMapping("/internal/coupons")
@RequiredArgsConstructor
public class InternalCouponController {

    private final CouponService couponService;

    @PostMapping("/{userCouponId}/lock")
    public Result<BigDecimal> lock(@PathVariable Long userCouponId,
                                   @RequestBody CouponLockRequest request) {
        return Result.ok(couponService.lock(userCouponId, request));
    }

    @PostMapping("/{userCouponId}/release")
    public Result<Void> release(@PathVariable Long userCouponId,
                                @RequestParam String orderNo) {
        couponService.release(userCouponId, orderNo);
        return Result.ok();
    }

    @PostMapping("/{userCouponId}/use")
    public Result<Void> use(@PathVariable Long userCouponId,
                            @RequestParam String orderNo) {
        couponService.use(userCouponId, orderNo);
        return Result.ok();
    }
}