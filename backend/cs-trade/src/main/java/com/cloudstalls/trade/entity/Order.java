package com.cloudstalls.trade.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_order")
public class Order extends BaseEntity {

    private String orderNo;
    private Long tenantId;
    private Long userId;
    private Long marketId;
    private Long stallId;
    private Long slotId;
    private Integer pickupNo;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private Long userCouponId;
    /** 0待支付 1已支付 2已接单 3制作中 4待取餐 5已完成 6已取消 7退款中 8已退款 */
    private Integer status;
    private String payChannel;
    private LocalDateTime payTime;
    private LocalDateTime finishTime;
    private LocalDateTime refundTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private String remark;
    private String idempotencyKey;
}