package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 下单时锁定优惠券的请求
 */
@Data
public class CouponLockRequest implements Serializable {

    private Long userId;
    private Long stallId;
    private BigDecimal amount;
    private String orderNo;
}