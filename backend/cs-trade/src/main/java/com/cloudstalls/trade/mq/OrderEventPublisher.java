package com.cloudstalls.trade.mq;

import com.cloudstalls.trade.config.RabbitConfig;
import com.cloudstalls.trade.entity.LocalMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 消息投递：本地消息表 + 发布确认
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publish(LocalMessage localMessage) {
        Message message = MessageBuilder.withBody(localMessage.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setMessageId(localMessage.getMsgId())
                .setHeader("msgType", localMessage.getRoutingKey())
                .build();
        rabbitTemplate.send(localMessage.getExchange(), localMessage.getRoutingKey(), message,
                new CorrelationData(localMessage.getMsgId()));
        log.info("发送消息 exchange={}, routingKey={}, msgId={}",
                localMessage.getExchange(), localMessage.getRoutingKey(), localMessage.getMsgId());
    }

    /**
     * 延迟队列：队列级 TTL（30min）+ 死信交换机，到期自动路由到超时消费队列。
     * 注意不要在同一队列里混用不同 TTL 的消息，否则会队头阻塞。
     */
    public void sendDelay(String orderNo) {
        String msgId = UUID.randomUUID().toString().replace("-", "");
        String body = "{\"orderNo\":\"" + orderNo + "\"}";
        Message message = MessageBuilder.withBody(body.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setMessageId(msgId)
                .setHeader("msgType", "order.timeout")
                .build();
        rabbitTemplate.send("", RabbitConfig.ORDER_DELAY_QUEUE, message);
        log.info("发送延迟消息 orderNo={}, msgId={}", orderNo, msgId);
    }
}