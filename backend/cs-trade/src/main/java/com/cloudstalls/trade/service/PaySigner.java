package com.cloudstalls.trade.service;

import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import com.cloudstalls.trade.config.TradeProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/**
 * 支付回调签名：sign = HMAC-SHA256(orderNo|tradeNo|amount|success)
 * <p>生产接入真实渠道时替换为渠道验签规则即可。</p>
 */
@Component
@RequiredArgsConstructor
public class PaySigner {

    private final TradeProperties tradeProperties;

    public String sign(String orderNo, String tradeNo, BigDecimal amount, boolean success) {
        String content = orderNo + "|" + tradeNo + "|" + amount.toPlainString() + "|" + success;
        HMac hmac = new HMac(HmacAlgorithm.HmacSHA256,
                tradeProperties.getPaySecret().getBytes(StandardCharsets.UTF_8));
        return hmac.digestHex(content);
    }

    public boolean verify(String orderNo, String tradeNo, BigDecimal amount, boolean success, String sign) {
        return sign != null && sign.equalsIgnoreCase(sign(orderNo, tradeNo, amount, success));
    }
}