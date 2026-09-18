package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.CouponLockRequest;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

/**
 * 营销服务内部接口：下单锁券、取消释放
 */
@FeignClient(name = "cs-marketing", contextId = "couponClient", path = "/internal",
        fallbackFactory = CouponClientFallback.class)
public interface CouponClient {

    @PostMapping("/coupons/{userCouponId}/lock")
    Result<BigDecimal> lock(@PathVariable("userCouponId") Long userCouponId,
                            @RequestBody CouponLockRequest request);

    @PostMapping("/coupons/{userCouponId}/release")
    Result<Void> release(@PathVariable("userCouponId") Long userCouponId,
                         @RequestParam("orderNo") String orderNo);
}