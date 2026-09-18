package com.cloudstalls.common.api;

import lombok.Getter;

/**
 * 业务错误码分段：
 * 0 成功 / 10xxx 认证权限 / 20xxx 参数校验 / 30xxx 业务规则 / 40xxx 外部依赖 / 50xxx 系统错误
 */
@Getter
public enum ErrorCode {

    SUCCESS(0, "ok"),

    UNAUTHORIZED(10001, "未登录或登录已失效"),
    TOKEN_EXPIRED(10002, "token 已过期"),
    FORBIDDEN(10003, "无权限"),
    TENANT_MISMATCH(10004, "租户不匹配"),

    PARAM_ERROR(20001, "参数校验失败"),
    FILE_TYPE_NOT_SUPPORTED(20002, "文件类型不支持"),
    NOT_FOUND(20003, "资源不存在"),

    STOCK_NOT_ENOUGH(30001, "库存不足"),
    OVER_LIMIT(30002, "超出限购"),
    ORDER_STATUS_INVALID(30003, "订单状态不允许该操作"),
    REPEAT_SUBMIT(30004, "重复提交"),
    STALL_NOT_OPEN(30005, "摊位未营业"),
    PACKAGE_NO_PERMISSION(30006, "套餐无权限"),
    COUPON_UNAVAILABLE(30007, "优惠券不可用"),
    REFUND_NOT_ALLOWED(30008, "当前订单不支持退款"),
    REFUND_STATUS_INVALID(30009, "退款单状态不允许该操作"),
    REFUND_ALREADY_EXISTS(30010, "该订单已有处理中的退款申请"),
    SEARCH_UNAVAILABLE(40004, "搜索服务暂不可用"),

    PAY_SIGN_ERROR(40001, "支付回调验签失败"),
    THIRD_PARTY_TIMEOUT(40002, "第三方服务超时"),
    MQ_SEND_FAIL(40003, "消息发送失败"),

    SYSTEM_ERROR(50000, "系统异常");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}