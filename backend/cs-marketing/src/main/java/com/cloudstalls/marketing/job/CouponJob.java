package com.cloudstalls.marketing.job;

import com.cloudstalls.marketing.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 用户券过期处理（生产可换 XXL-Job）
 */
@Component
@RequiredArgsConstructor
public class CouponJob {

    private final CouponService couponService;

    @Scheduled(fixedDelay = 600_000, initialDelay = 120_000)
    public void expireUserCoupons() {
        couponService.expireCoupons();
    }
}