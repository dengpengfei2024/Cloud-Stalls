package com.cloudstalls.product;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 商品与搜索服务
 */
@SpringBootApplication(scanBasePackages = "com.cloudstalls")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudstalls.api.client")
@MapperScan(basePackages = "com.cloudstalls", annotationClass = Mapper.class)
public class ProductApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductApplication.class, args);
    }
}