package com.cloudstalls.api.event;

import lombok.Data;

import java.io.Serializable;

/**
 * 订单状态变更事件（同一 orderNo 路由到同一队列，配合单消费者保证顺序）
 */
@Data
public class OrderStatusEvent implements Serializable {

    private String orderNo;
    private Long userId;
    private Long stallId;
    private Integer fromStatus;
    private Integer toStatus;
    private Integer pickupNo;
    private String remark;
}