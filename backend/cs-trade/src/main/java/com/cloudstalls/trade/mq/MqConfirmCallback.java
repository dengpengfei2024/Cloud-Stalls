package com.cloudstalls.trade.mq;

import com.cloudstalls.trade.service.LocalMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 发布确认 + 退回回调：只有 broker 确认后才把本地消息标记为已投递
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MqConfirmCallback implements RabbitTemplate.ConfirmCallback, RabbitTemplate.ReturnsCallback {

    private final LocalMessageService localMessageService;

    @Override
    public void confirm(CorrelationData correlationData, boolean ack, String cause) {
        if (correlationData == null || correlationData.getId() == null) {
            return;
        }
        String msgId = correlationData.getId();
        if (ack) {
            localMessageService.markConfirmed(msgId);
            log.debug("消息已被 Broker 确认 msgId={}", msgId);
        } else {
            // 未确认：保留待投递状态，指数退避后由定时任务重投
            localMessageService.scheduleRetry(msgId);
        }
    }

    @Override
    public void returnedMessage(ReturnedMessage returned) {
        String msgId = returned.getMessage().getMessageProperties().getMessageId();
        log.error("消息不可路由 msgId={}, replyText={}", msgId, returned.getReplyText());
        if (msgId != null) {
            // 队列可能尚未被消费方声明（例如营销服务未启动），保留消息并退避重投
            localMessageService.scheduleRetry(msgId);
        }
    }
}