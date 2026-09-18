package com.cloudstalls.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 3，访问 /swagger-ui/index.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cloudStallsOpenApi() {
        return new OpenAPI().info(new Info()
                .title("云上小摊 · CloudStalls API")
                .version("v1.0.0")
                .description("面向市集/夜市运营方的摊位管理与交易平台（开发期单库、逻辑分服务）"));
    }
}