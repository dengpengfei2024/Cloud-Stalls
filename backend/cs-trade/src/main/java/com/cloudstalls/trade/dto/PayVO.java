package com.cloudstalls.trade.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class PayVO {

    private String orderNo;
    private String tradeNo;
    private String channel = "MOCK";
    private BigDecimal amount;
    /** 沙箱模式：直接调用 /open/pay/mock-success/{orderNo} 即可完成支付 */
    private boolean mock;
    private Map<String, String> payParams = new LinkedHashMap<>();
}