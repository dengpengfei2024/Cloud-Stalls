package com.cloudstalls.governance;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 治理与看板服务：信用分规则与流水、经营看板聚合
 */
@SpringBootApplication(scanBasePackages = "com.cloudstalls")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudstalls.api.client")
@EnableScheduling
@MapperScan(basePackages = "com.cloudstalls", annotationClass = Mapper.class)
public class GovernanceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GovernanceApplication.class, args);
    }
}