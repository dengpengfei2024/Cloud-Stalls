package com.cloudstalls.trade.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 交易配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "cs.trade")
public class TradeProperties {

    /** 未支付订单自动取消时间（分钟），对应 TTL + DLX 延迟队列 */
    private long delayMinutes = 30;

    /** 同一时段同一用户最多下单数 */
    private int perUserLimit = 3;

    /** 取餐号前缀，最终展示为 A012 */
    private String pickupPrefix = "A";

    /** 支付回调验签密钥（沙箱） */
    private String paySecret = "cloud-stalls-pay-secret-2026";

    /** 是否开启模拟支付成功接口，生产环境必须关闭 */
    private boolean payMockEnabled = true;

    /** 搜索/营销等异步事件开关 */
    private boolean eventEnabled = true;
}