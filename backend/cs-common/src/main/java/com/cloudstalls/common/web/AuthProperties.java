package com.cloudstalls.common.web;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 认证相关配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "cs.auth")
public class AuthProperties {

    /** 内部调用令牌：服务间 /internal/** 接口必须携带，避免被外部直接访问 */
    private String internalToken = "change-me-internal-token";

    /** 完全放行的路径（不区分方法） */
    private List<String> permitAllPaths = new ArrayList<>(List.of(
            "/api/v1/auth/**",
            "/api/v1/open/**",
            "/api/v1/common/dict/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-resources/**",
            "/error",
            "/actuator/**"
    ));

    /** 仅 GET 放行的路径（C 端浏览接口，匿名可访问） */
    private List<String> anonymousGetPaths = new ArrayList<>(List.of(
            "/api/v1/user/markets",
            "/api/v1/user/markets/**",
            "/api/v1/user/stalls",
            "/api/v1/user/stalls/**",
            "/api/v1/user/search",
            "/api/v1/user/search/**",
            "/api/v1/user/products/**",
            "/api/v1/user/posts",
            "/api/v1/user/posts/**",
            "/api/v1/user/rank",
            "/api/v1/user/rank/**",
            "/api/v1/user/activities",
            "/api/v1/user/activities/**"
    ));
}