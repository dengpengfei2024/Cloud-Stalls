package com.cloudstalls.trade.service;

import com.cloudstalls.api.event.OrderStatusEvent;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.trade.config.RabbitConfig;
import com.cloudstalls.trade.entity.LocalMessage;
import com.cloudstalls.trade.entity.Order;
import com.cloudstalls.trade.entity.OrderItem;
import com.cloudstalls.trade.entity.OrderStatusLog;
import com.cloudstalls.trade.mapper.OrderItemMapper;
import com.cloudstalls.trade.mapper.OrderMapper;
import com.cloudstalls.trade.mapper.OrderStatusLogMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 下单事务：订单 + 明细 + 状态日志 + 本地消息表 同一个本地事务提交
 * <p>独立成 Bean 是为了让 @Transactional 真正生效（避免同类自调用失效）。</p>
 */
@Service
@RequiredArgsConstructor
public class OrderTxService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper statusLogMapper;
    private final LocalMessageService localMessageService;
    private final ObjectMapper objectMapper;

    @Transactional(rollbackFor = Exception.class)
    public LocalMessage saveNewOrder(Order order, List<OrderItem> items) {
        orderMapper.insert(order);
        for (OrderItem item : items) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }
        insertLog(order.getOrderNo(), null, order.getStatus(), "USER", "创建订单");

        OrderStatusEvent event = new OrderStatusEvent();
        event.setOrderNo(order.getOrderNo());
        event.setUserId(order.getUserId());
        event.setStallId(order.getStallId());
        event.setToStatus(order.getStatus());
        event.setRemark("订单创建");

        LocalMessage message = localMessageService.create(RabbitConfig.ORDER_EXCHANGE,
                RabbitConfig.ROUTING_ORDER_CREATED, toJson(event));
        localMessageService.save(message);
        return message;
    }

    public void insertLog(String orderNo, Integer from, Integer to, String operator, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderNo(orderNo);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperator(operator);
        log.setRemark(remark);
        statusLogMapper.insert(log);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "消息序列化失败");
        }
    }
}