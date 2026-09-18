package com.cloudstalls.api.event;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单支付成功事件：营销（券核销、热榜）、治理（信用）、搜索等下游消费
 */
@Data
public class OrderPaidEvent implements Serializable {

    private String orderNo;
    private Long userId;
    private Long tenantId;
    private Long marketId;
    private Long stallId;
    private Long userCouponId;
    private BigDecimal payAmount;
    private LocalDateTime payTime;
    private String payChannel;
    private List<Item> items = new ArrayList<>();

    @Data
    public static class Item implements Serializable {
        private Long productId;
        private String productName;
        private Integer quantity;
        private BigDecimal amount;
    }
}