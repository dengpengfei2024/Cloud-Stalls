package com.cloudstalls.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券模板：stall_id = 0 表示平台券
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_coupon")
public class Coupon extends BaseEntity {

    private Long stallId;
    private String name;
    /** 1 满减 2 折扣 */
    private Integer type;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private Integer total;
    private Integer remain;
    private Integer perUserLimit;
    private LocalDateTime validStart;
    private LocalDateTime validEnd;
    private Integer status;
}