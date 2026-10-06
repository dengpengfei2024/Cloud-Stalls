package com.cloudstalls.market.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MQ 声明：市集服务只负责发信用事件，队列由治理服务声明
 */
@Configuration
public class MqConfig {

    public static final String CREDIT_EXCHANGE = "cs.credit.exchange";
    public static final String CREDIT_ROUTING_KEY = "credit.event";

    @Bean
    public TopicExchange creditExchange() {
        return new TopicExchange(CREDIT_EXCHANGE, true, false);
    }
}