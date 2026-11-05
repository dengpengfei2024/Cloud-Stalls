package com.cloudstalls.marketing;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 营销与内容服务：优惠券、活动、打卡笔记、关注、热榜
 */
@SpringBootApplication(scanBasePackages = "com.cloudstalls")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudstalls.api.client")
@EnableScheduling
@MapperScan(basePackages = "com.cloudstalls", annotationClass = Mapper.class)
public class MarketingApplication {

    public static void main(String[] args) {
        SpringApplication.run(MarketingApplication.class, args);
    }
}