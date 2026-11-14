package com.cloudstalls.governance.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 信用事件 MQ 拓扑
 */
@Configuration
public class GovernanceMqConfig {

    public static final String CREDIT_EXCHANGE = "cs.credit.exchange";
    public static final String CREDIT_QUEUE = "cs.credit.event.queue";
    public static final String CREDIT_ROUTING_KEY = "credit.event";

    public static final String GOVERNANCE_DLX = "cs.governance.dlx.exchange";
    public static final String CREDIT_DLQ = "cs.credit.event.dlq";

    @Bean
    public TopicExchange creditExchange() {
        return new TopicExchange(CREDIT_EXCHANGE, true, false);
    }

    @Bean
    public Queue creditEventQueue() {
        return QueueBuilder.durable(CREDIT_QUEUE)
                .deadLetterExchange(GOVERNANCE_DLX)
                .deadLetterRoutingKey(CREDIT_DLQ)
                .build();
    }

    @Bean
    public Binding creditEventBinding() {
        return BindingBuilder.bind(creditEventQueue()).to(creditExchange()).with(CREDIT_ROUTING_KEY);
    }

    @Bean
    public DirectExchange governanceDlx() {
        return new DirectExchange(GOVERNANCE_DLX, true, false);
    }

    @Bean
    public Queue creditDlq() {
        return QueueBuilder.durable(CREDIT_DLQ).build();
    }

    @Bean
    public Binding creditDlqBinding() {
        return BindingBuilder.bind(creditDlq()).to(governanceDlx()).with(CREDIT_DLQ);
    }
}