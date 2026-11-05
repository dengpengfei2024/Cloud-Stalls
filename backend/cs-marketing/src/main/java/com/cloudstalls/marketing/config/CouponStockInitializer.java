package com.cloudstalls.marketing.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.marketing.entity.Coupon;
import com.cloudstalls.marketing.mapper.CouponMapper;
import com.cloudstalls.marketing.service.CouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时把有效券的库存同步到 Redis，保证种子数据也能直接领券
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CouponStockInitializer implements ApplicationRunner {

    private final CouponMapper couponMapper;
    private final CouponService couponService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            couponMapper.selectList(Wrappers.<Coupon>lambdaQuery()
                            .eq(Coupon::getStatus, 1))
                    .forEach(couponService::initStock);
            log.info("优惠券库存初始化完成");
        } catch (Exception e) {
            log.warn("优惠券库存初始化失败，不影响启动", e);
        }
    }
}