package com.cloudstalls.trade.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 退款单状态：
 * 0 待审核 -> 1 退款中 -> 2 已退款
 * 0 待审核 -> 3 已驳回/已撤销
 */
@Getter
public enum RefundStatus {

    PENDING(0, "待审核"),
    REFUNDING(1, "退款中"),
    REFUNDED(2, "已退款"),
    REJECTED(3, "已驳回");

    private final int code;
    private final String label;

    RefundStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(Integer code) {
        if (code == null) {
            return "";
        }
        return Arrays.stream(values()).filter(s -> s.code == code)
                .map(RefundStatus::getLabel).findFirst().orElse("");
    }
}