package com.cloudstalls.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "cs.gateway")
public class GatewayAuthProperties {

    /** 与服务端保持一致的 HS256 密钥 */
    private String jwtSecret = "change-me-please-32-bytes-minimum-000";

    /** 完全放行的路径 */
    private List<String> permitAll = new ArrayList<>(List.of(
            "/api/v1/auth/**",
            "/api/v1/open/**",
            "/api/v1/common/dict/**",
            "/files/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/actuator/**"
    ));

    /** 仅 GET 放行的浏览接口 */
    private List<String> anonymousGet = new ArrayList<>(List.of(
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