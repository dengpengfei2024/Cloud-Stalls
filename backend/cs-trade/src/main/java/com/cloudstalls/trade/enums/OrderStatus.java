package com.cloudstalls.trade.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 订单状态机：
 * 0 待支付 -> 1 已支付 -> 2 已接单 -> 3 制作中 -> 4 待取餐 -> 5 已完成
 * 0 -> 6 已取消；1/2/3 -> 7 退款中 -> 8 已退款
 */
@Getter
public enum OrderStatus {

    WAIT_PAY(0, "待支付"),
    PAID(1, "已支付"),
    ACCEPTED(2, "已接单"),
    MAKING(3, "制作中"),
    READY(4, "待取餐"),
    FINISHED(5, "已完成"),
    CANCELED(6, "已取消"),
    REFUNDING(7, "退款中"),
    REFUNDED(8, "已退款");

    private final int code;
    private final String label;

    OrderStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public static OrderStatus of(int code) {
        return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知订单状态: " + code));
    }

    public static String labelOf(Integer code) {
        if (code == null) {
            return "";
        }
        return Arrays.stream(values()).filter(s -> s.code == code)
                .map(OrderStatus::getLabel).findFirst().orElse("");
    }
}