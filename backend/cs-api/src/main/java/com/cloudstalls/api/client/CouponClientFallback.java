package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.CouponLockRequest;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class CouponClientFallback implements FallbackFactory<CouponClient> {

    @Override
    public CouponClient create(Throwable cause) {
        return new CouponClient() {
            @Override
            public Result<BigDecimal> lock(Long userCouponId, CouponLockRequest request) {
                return Result.fail(ErrorCode.THIRD_PARTY_TIMEOUT.getCode(), "营销服务不可用，暂不能使用优惠券");
            }

            @Override
            public Result<Void> release(Long userCouponId, String orderNo) {
                return Result.ok();
            }
        };
    }
}