package com.cloudstalls.trade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 支付回调（沙箱）：sign = HMAC-SHA256(orderNo|tradeNo|amount|success)
 */
@Data
public class PayCallbackRequest {

    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    @NotBlank(message = "交易号不能为空")
    private String tradeNo;

    @NotNull(message = "金额不能为空")
    private BigDecimal amount;

    private Boolean success = Boolean.TRUE;

    @NotBlank(message = "签名不能为空")
    private String sign;

    private String raw;
}