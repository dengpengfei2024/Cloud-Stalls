package com.cloudstalls.trade.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class OrderCreateRequest {

    @NotNull(message = "摊位不能为空")
    private Long stallId;

    @NotNull(message = "时段不能为空")
    private Long slotId;

    @NotEmpty(message = "至少选择一个商品")
    @Valid
    private List<OrderItemRequest> items;

    private Long userCouponId;

    private String remark;
}