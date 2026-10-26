package com.cloudstalls.trade.config;

import com.cloudstalls.trade.mq.MqConfirmCallback;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 拓扑（交易侧）：
 * order.exchange(topic)  业务事件
 * order.delay.queue      TTL 30min，到期死信到 order.timeout.queue
 * order.timeout.queue    超时未支付取消
 * order.dlq              死信兜底
 */
@Configuration
@RequiredArgsConstructor
public class RabbitConfig {

    public static final String ORDER_EXCHANGE = "cs.order.exchange";
    public static final String DELAY_EXCHANGE = "cs.order.dlx.exchange";
    public static final String ORDER_DELAY_QUEUE = "cs.order.delay.queue";
    public static final String ORDER_TIMEOUT_QUEUE = "cs.order.timeout.queue";
    public static final String ORDER_CREATED_QUEUE = "cs.order.created.queue";
    public static final String ORDER_DLQ = "cs.order.dlq";

    public static final String ROUTING_ORDER_CREATED = "order.created";
    public static final String ROUTING_ORDER_PAID = "order.paid";
    public static final String ROUTING_ORDER_STATUS = "order.status";
    public static final String ROUTING_ORDER_TIMEOUT = "order.timeout";
    public static final String ROUTING_ORDER_DLQ = "order.dlq";

    private final TradeProperties tradeProperties;

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange orderDlxExchange() {
        return new DirectExchange(DELAY_EXCHANGE, true, false);
    }

    @Bean
    public Queue orderDelayQueue() {
        long ttl = tradeProperties.getDelayMinutes() * 60 * 1000;
        return QueueBuilder.durable(ORDER_DELAY_QUEUE)
                .ttl((int) ttl)
                .deadLetterExchange(DELAY_EXCHANGE)
                .deadLetterRoutingKey(ROUTING_ORDER_TIMEOUT)
                .build();
    }

    @Bean
    public Queue orderTimeoutQueue() {
        return QueueBuilder.durable(ORDER_TIMEOUT_QUEUE)
                .deadLetterExchange(DELAY_EXCHANGE)
                .deadLetterRoutingKey(ROUTING_ORDER_DLQ)
                .build();
    }

    @Bean
    public Queue orderDlq() {
        return QueueBuilder.durable(ORDER_DLQ).build();
    }

    @Bean
    public Queue orderCreatedQueue() {
        return QueueBuilder.durable(ORDER_CREATED_QUEUE)
                .deadLetterExchange(DELAY_EXCHANGE)
                .deadLetterRoutingKey(ROUTING_ORDER_DLQ)
                .build();
    }

    @Bean
    public Binding orderCreatedBinding() {
        return BindingBuilder.bind(orderCreatedQueue()).to(orderExchange()).with(ROUTING_ORDER_CREATED);
    }

    @Bean
    public Binding orderTimeoutBinding() {
        return BindingBuilder.bind(orderTimeoutQueue()).to(orderDlxExchange()).with(ROUTING_ORDER_TIMEOUT);
    }

    @Bean
    public Binding orderDlqBinding() {
        return BindingBuilder.bind(orderDlq()).to(orderDlxExchange()).with(ROUTING_ORDER_DLQ);
    }

    @Bean
    public Jackson2JsonMessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         Jackson2JsonMessageConverter converter,
                                         MqConfirmCallback confirmCallback) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        template.setMandatory(true);
        template.setConfirmCallback(confirmCallback);
        template.setReturnsCallback(confirmCallback);
        return template;
    }
}