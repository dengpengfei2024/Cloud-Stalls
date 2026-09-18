package com.cloudstalls.common.util;

import com.cloudstalls.common.context.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 工具：签发与解析（HS256）
 */
@Component
@RequiredArgsConstructor
public class JwtUtils {

    private final JwtProperties jwtProperties;

    public String createToken(LoginUser user) {
        Instant now = Instant.now();
        Instant expire = now.plusSeconds(jwtProperties.getExpireMinutes() * 60);
        return Jwts.builder()
                .issuer(jwtProperties.getIssuer())
                .subject(String.valueOf(user.userId()))
                .claim("tid", user.tenantId())
                .claim("utype", user.userType())
                .claim("ver", user.tokenVersion())
                .id(UUID.randomUUID().toString().replace("-", ""))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expire))
                .signWith(key())
                .compact();
    }

    public LoginUser parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Long userId = Long.valueOf(claims.getSubject());
        Long tenantId = toLong(claims.get("tid"));
        Integer userType = toInt(claims.get("utype"));
        Integer tokenVersion = toInt(claims.get("ver"));
        return new LoginUser(userId, tenantId, userType, tokenVersion);
    }

    private SecretKey key() {
        byte[] bytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("cs.jwt.secret 至少需要 32 字节");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    private Long toLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private Integer toInt(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }
}