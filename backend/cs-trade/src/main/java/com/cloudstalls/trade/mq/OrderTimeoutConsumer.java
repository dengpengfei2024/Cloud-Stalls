package com.cloudstalls.trade.mq;

import com.cloudstalls.common.mq.MqConsumeService;
import com.cloudstalls.trade.config.RabbitConfig;
import com.cloudstalls.trade.service.OrderService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 超时未支付取消消费者：手动 ack + 消费幂等 + 失败进死信
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutConsumer {

    private static final String CONSUMER = "cs-trade-order-timeout";

    private final OrderService orderService;
    private final MqConsumeService mqConsumeService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitConfig.ORDER_TIMEOUT_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String msgId = message.getMessageProperties().getMessageId();
        try {
            if (!mqConsumeService.tryConsume(msgId, CONSUMER)) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            JsonNode node = objectMapper.readTree(new String(message.getBody(), StandardCharsets.UTF_8));
            String orderNo = node.path("orderNo").asText(null);
            if (orderNo != null) {
                orderService.timeout(orderNo);
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理超时订单失败 msgId={}", msgId, e);
            // 不重新入队，避免毒消息打满队列；死信由补偿任务处理
            channel.basicNack(deliveryTag, false, false);
        }
    }
}