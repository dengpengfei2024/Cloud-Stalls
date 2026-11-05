package com.cloudstalls.marketing.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserCouponVO {

    private Long id;
    private Long couponId;
    private Long stallId;
    private String couponName;
    private Integer type;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    /** 0 未用 1 已用 2 过期 3 锁定 */
    private Integer status;
    private String orderNo;
    private LocalDateTime expireTime;
}