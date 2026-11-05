package com.cloudstalls.marketing.mq;

import com.cloudstalls.api.event.OrderPaidEvent;
import com.cloudstalls.common.mq.MqConsumeService;
import com.cloudstalls.marketing.config.MarketingMqConfig;
import com.cloudstalls.marketing.service.CouponService;
import com.cloudstalls.marketing.service.RankService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 支付成功事件消费者：核销优惠券 + 累加热销榜
 * <p>消费幂等由 t_mq_consume_log 唯一键保证。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPaidConsumer {

    private static final String CONSUMER = "cs-marketing-order-paid";

    private final MqConsumeService mqConsumeService;
    private final CouponService couponService;
    private final RankService rankService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MarketingMqConfig.ORDER_PAID_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String msgId = message.getMessageProperties().getMessageId();
        try {
            if (!mqConsumeService.tryConsume(msgId, CONSUMER)) {
                channel.basicAck(deliveryTag, false);
                return;
            }
            OrderPaidEvent event = objectMapper.readValue(message.getBody(), OrderPaidEvent.class);
            if (event.getUserCouponId() != null) {
                try {
                    couponService.use(event.getUserCouponId(), event.getOrderNo());
                } catch (Exception e) {
                    log.error("核销优惠券失败 orderNo={}", event.getOrderNo(), e);
                }
            }
            int quantity = event.getItems() == null ? 1 : event.getItems().stream()
                    .mapToInt(item -> item.getQuantity() == null ? 1 : item.getQuantity())
                    .sum();
            rankService.increase(event.getStallId(), Math.max(quantity, 1));
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理支付成功事件失败 msgId={}", msgId, e);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}