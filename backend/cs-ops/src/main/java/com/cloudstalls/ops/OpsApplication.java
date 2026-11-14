package com.cloudstalls.ops;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * AIDBA：指标采集、慢 SQL 诊断、告警、巡检、运维知识库
 * <p>边界：只做采集/诊断/建议，不自动执行修复。</p>
 */
@SpringBootApplication(scanBasePackages = "com.cloudstalls")
@EnableDiscoveryClient
@EnableScheduling
@MapperScan(basePackages = "com.cloudstalls", annotationClass = Mapper.class)
public class OpsApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpsApplication.class, args);
    }
}