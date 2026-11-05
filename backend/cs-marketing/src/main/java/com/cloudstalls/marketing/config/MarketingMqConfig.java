package com.cloudstalls.marketing.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 营销侧 MQ：消费 order.paid，失败进自己的死信队列
 */
@Configuration
public class MarketingMqConfig {

    public static final String ORDER_EXCHANGE = "cs.order.exchange";
    public static final String ORDER_PAID_QUEUE = "cs.order.paid.queue";
    public static final String ORDER_PAID_ROUTING = "order.paid";

    public static final String MARKETING_DLX = "cs.marketing.dlx.exchange";
    public static final String ORDER_PAID_DLQ = "cs.order.paid.dlq";

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE, true, false);
    }

    @Bean
    public Queue orderPaidQueue() {
        return QueueBuilder.durable(ORDER_PAID_QUEUE)
                .deadLetterExchange(MARKETING_DLX)
                .deadLetterRoutingKey(ORDER_PAID_DLQ)
                .build();
    }

    @Bean
    public Binding orderPaidBinding() {
        return BindingBuilder.bind(orderPaidQueue()).to(orderExchange()).with(ORDER_PAID_ROUTING);
    }

    @Bean
    public DirectExchange marketingDlx() {
        return new DirectExchange(MARKETING_DLX, true, false);
    }

    @Bean
    public Queue orderPaidDlq() {
        return QueueBuilder.durable(ORDER_PAID_DLQ).build();
    }

    @Bean
    public Binding orderPaidDlqBinding() {
        return BindingBuilder.bind(orderPaidDlq()).to(marketingDlx()).with(ORDER_PAID_DLQ);
    }
}