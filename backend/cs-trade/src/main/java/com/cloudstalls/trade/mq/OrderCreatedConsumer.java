package com.cloudstalls.trade.mq;

import com.cloudstalls.common.mq.MqConsumeService;
import com.cloudstalls.trade.config.RabbitConfig;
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
 * 订单创建事件消费者：演示"下单 -> 异步通知/预占资源"的可靠投递链路。
 * <p>生产可在此处给商户发站内信、语音提醒或 WebSocket 推送。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreatedConsumer {

    private static final String CONSUMER = "cs-trade-order-created";

    private final MqConsumeService mqConsumeService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitConfig.ORDER_CREATED_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String msgId = message.getMessageProperties().getMessageId();
        try {
            if (!mqConsumeService.tryConsume(msgId, CONSUMER)) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            JsonNode node = objectMapper.readTree(new String(message.getBody(), StandardCharsets.UTF_8));
            log.info("收到订单创建事件 orderNo={}, stallId={}",
                    node.path("orderNo").asText(), node.path("stallId").asText());
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理订单创建事件失败 msgId={}", msgId, e);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}