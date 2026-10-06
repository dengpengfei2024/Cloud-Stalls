package com.cloudstalls.market;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 市集与摊位服务
 */
@SpringBootApplication(scanBasePackages = "com.cloudstalls")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudstalls.api.client")
@EnableScheduling
@MapperScan(basePackages = "com.cloudstalls", annotationClass = Mapper.class)
public class MarketApplication {

    public static void main(String[] args) {
        SpringApplication.run(MarketApplication.class, args);
    }
}