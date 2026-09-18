package com.cloudstalls.api.config;

import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.web.AuthProperties;
import feign.RequestInterceptor;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Feign 统一拦截器：
 * 1. 携带内部令牌，通过服务端 /internal/** 校验；
 * 2. 透传 traceId，保证跨服务日志可串联。
 */
@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor internalRequestInterceptor(AuthProperties authProperties) {
        return template -> {
            template.header("X-Internal-Token", authProperties.getInternalToken());
            template.header("X-Tenant-Id", String.valueOf(TenantContext.getTenantId()));
            String traceId = MDC.get("traceId");
            if (StringUtils.hasText(traceId)) {
                template.header("X-Trace-Id", traceId);
            }
        };
    }
}