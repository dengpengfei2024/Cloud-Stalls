package com.cloudstalls.trade.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.trade.config.TradeProperties;
import com.cloudstalls.trade.dto.PayCallbackRequest;
import com.cloudstalls.trade.dto.PayVO;
import com.cloudstalls.trade.entity.Order;
import com.cloudstalls.trade.entity.PaymentRecord;
import com.cloudstalls.trade.enums.OrderStatus;
import com.cloudstalls.trade.mapper.OrderMapper;
import com.cloudstalls.trade.mapper.PaymentRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 支付（沙箱）：
 * 1. 下单后调用 pay 获取模拟支付参数；
 * 2. 渠道回调 /open/pay/callback/{channel} 验签 + 状态机 CAS + 幂等；
 * 3. 开发期可用 /open/pay/mock-success/{orderNo} 直接模拟成功回调。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final PaySigner paySigner;
    private final TradeProperties tradeProperties;

    @Transactional(rollbackFor = Exception.class)
    public PayVO pay(Long userId, String orderNo) {
        Order order = orderService.requireByNo(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权支付该订单");
        }
        if (order.getStatus() != OrderStatus.WAIT_PAY.getCode()) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "订单不是待支付状态");
        }
        PaymentRecord record = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderNo, orderNo)
                .eq(PaymentRecord::getStatus, 0)
                .orderByDesc(PaymentRecord::getId)
                .last("LIMIT 1"));
        if (record == null) {
            record = new PaymentRecord();
            record.setOrderNo(orderNo);
            record.setChannel("MOCK");
            record.setTradeNo("MOCK" + System.currentTimeMillis()
                    + UUID.randomUUID().toString().substring(0, 6));
            record.setAmount(order.getPayAmount());
            record.setStatus(0);
            paymentRecordMapper.insert(record);
        }
        PayVO vo = new PayVO();
        vo.setOrderNo(orderNo);
        vo.setTradeNo(record.getTradeNo());
        vo.setChannel(record.getChannel());
        vo.setAmount(record.getAmount());
        vo.setMock(tradeProperties.isPayMockEnabled());
        vo.getPayParams().put("tradeNo", record.getTradeNo());
        vo.getPayParams().put("mockSuccessUrl", "/api/v1/open/pay/mock-success/" + orderNo);
        return vo;
    }

    /**
     * 支付回调：验签 -> 幂等 -> 订单 CAS -> 支付流水更新
     */
    @Transactional(rollbackFor = Exception.class)
    public void callback(String channel, PayCallbackRequest request) {
        boolean success = !Boolean.FALSE.equals(request.getSuccess());
        if (!paySigner.verify(request.getOrderNo(), request.getTradeNo(),
                request.getAmount(), success, request.getSign())) {
            throw new BizException(ErrorCode.PAY_SIGN_ERROR);
        }
        Order order = orderService.requireByNo(request.getOrderNo());
        if (request.getAmount().compareTo(order.getPayAmount()) != 0) {
            throw new BizException(ErrorCode.PAY_SIGN_ERROR, "回调金额与订单不匹配");
        }

        PaymentRecord record = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getTradeNo, request.getTradeNo())
                .last("LIMIT 1"));
        if (record == null) {
            record = new PaymentRecord();
            record.setOrderNo(order.getOrderNo());
            record.setChannel(channel);
            record.setTradeNo(request.getTradeNo());
            record.setAmount(request.getAmount());
            record.setStatus(0);
            paymentRecordMapper.insert(record);
        }

        if (!success) {
            record.setStatus(2);
            record.setCallbackTime(LocalDateTime.now());
            record.setRaw(request.getRaw());
            paymentRecordMapper.updateById(record);
            return;
        }

        // 订单状态机幂等：已支付/已取消由 paySuccess 内部处理
        orderService.paySuccess(order.getOrderNo(), channel, request.getTradeNo(), request.getAmount());

        record.setStatus(1);
        record.setCallbackTime(LocalDateTime.now());
        record.setRaw(request.getRaw());
        paymentRecordMapper.updateById(record);
        log.info("支付回调处理成功 orderNo={}, tradeNo={}", order.getOrderNo(), request.getTradeNo());
    }

    /**
     * 开发期模拟回调参数：签名由服务端生成，方便 Swagger 直接联调
     */
    public PayCallbackRequest mockRequest(String orderNo) {
        if (!tradeProperties.isPayMockEnabled()) {
            throw new BizException(ErrorCode.FORBIDDEN, "模拟支付已关闭");
        }
        Order order = orderService.requireByNo(orderNo);
        // 复用 pay() 已创建的流水号，避免回调再生成一条支付记录
        PaymentRecord pending = paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderNo, orderNo)
                .eq(PaymentRecord::getStatus, 0)
                .orderByDesc(PaymentRecord::getId)
                .last("LIMIT 1"));
        String tradeNo = pending != null && pending.getTradeNo() != null
                ? pending.getTradeNo() : "MOCK" + orderNo;
        PayCallbackRequest request = new PayCallbackRequest();
        request.setOrderNo(orderNo);
        request.setTradeNo(tradeNo);
        request.setAmount(order.getPayAmount());
        request.setSuccess(Boolean.TRUE);
        request.setSign(paySigner.sign(orderNo, tradeNo, order.getPayAmount(), true));
        request.setRaw("{\"mock\":true}");
        return request;
    }

    public BigDecimal queryAmount(String orderNo) {
        return orderService.requireByNo(orderNo).getPayAmount();
    }
}