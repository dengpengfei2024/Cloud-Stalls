package com.cloudstalls.trade.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class OrderVO {

    private String orderNo;
    private Long marketId;
    private Long stallId;
    private String stallName;
    private Long slotId;
    private Integer pickupNo;
    private String pickupNoText;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private Long userCouponId;
    private Integer status;
    private String statusText;
    private String payChannel;
    private LocalDateTime payTime;
    private LocalDateTime finishTime;
    private LocalDateTime refundTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private String remark;
    private LocalDateTime createTime;
    private List<OrderItemVO> items = new ArrayList<>();
}