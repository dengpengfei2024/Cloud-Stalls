package com.cloudstalls.common.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.TimeZone;

/**
 * JSON 序列化约定：
 * 1. 金额（BigDecimal）序列化为字符串，避免前端精度丢失；
 * 2. 时间统一 yyyy-MM-dd HH:mm:ss（东八区）。
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> builder
                .serializerByType(BigDecimal.class, ToStringSerializer.instance)
                .serializers(new LocalDateTimeSerializer(DATE_TIME))
                .serializers(new LocalDateSerializer(DATE))
                .serializers(new LocalTimeSerializer(TIME))
                .deserializers(new LocalDateTimeDeserializer(DATE_TIME))
                .deserializers(new LocalDateDeserializer(DATE))
                .deserializers(new LocalTimeDeserializer(TIME))
                .timeZone(TimeZone.getTimeZone("Asia/Shanghai"))
                .failOnUnknownProperties(false);
    }
}