package com.cloudstalls.governance.mq;

import com.cloudstalls.api.event.CreditEvent;
import com.cloudstalls.common.mq.MqConsumeService;
import com.cloudstalls.governance.config.GovernanceMqConfig;
import com.cloudstalls.governance.service.CreditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 信用事件消费者：出勤、准时、抽检等事件异步算分
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreditEventConsumer {

    private static final String CONSUMER = "cs-governance-credit-event";

    private final CreditService creditService;
    private final MqConsumeService mqConsumeService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = GovernanceMqConfig.CREDIT_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String msgId = message.getMessageProperties().getMessageId();
        try {
            if (!mqConsumeService.tryConsume(msgId, CONSUMER)) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            CreditEvent event = objectMapper.readValue(message.getBody(), CreditEvent.class);
            creditService.applyEvent(event);
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理信用事件失败 msgId={}", msgId, e);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}