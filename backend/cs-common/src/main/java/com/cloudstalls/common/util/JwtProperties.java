package com.cloudstalls.common.util;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置：网关与服务共用同一密钥
 */
@Data
@Component
@ConfigurationProperties(prefix = "cs.jwt")
public class JwtProperties {

    /** HS256 密钥，长度必须 >= 32 字节 */
    private String secret = "change-me-please-32-bytes-minimum-000";

    /** 访问令牌有效期（分钟） */
    private long expireMinutes = 120;

    private String issuer = "cloud-stalls";
}