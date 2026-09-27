package com.cloudstalls.gateway.filter;

import com.cloudstalls.gateway.config.GatewayAuthProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 网关鉴权过滤器：
 * 1. 生成/透传 traceId；
 * 2. 白名单直接放行；
 * 3. 校验 JWT 后把 userId/tenantId/userType/tokenVersion 写入请求头，并剔除客户端伪造的同名头；
 * 4. 未登录/过期返回统一的 401 JSON。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();
    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_TENANT_ID = "X-Tenant-Id";
    private static final String HEADER_USER_TYPE = "X-User-Type";
    private static final String HEADER_TOKEN_VERSION = "X-Token-Version";
    private static final String HEADER_TRACE_ID = "X-Trace-Id";

    private final GatewayAuthProperties properties;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String traceId = request.getHeaders().getFirst(HEADER_TRACE_ID);
        if (!StringUtils.hasText(traceId)) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
        exchange.getResponse().getHeaders().set(HEADER_TRACE_ID, traceId);

        if (HttpMethod.OPTIONS.equals(request.getMethod())) {
            return chain.filter(exchange.mutate().request(withTrace(request, traceId).build()).build());
        }

        boolean permit = isPermitAll(request, path);
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            try {
                Claims claims = parse(token);
                ServerHttpRequest mutated = withTrace(request, traceId)
                        .header(HEADER_USER_ID, claims.getSubject())
                        .header(HEADER_TENANT_ID, stringValue(claims.get("tid")))
                        .header(HEADER_USER_TYPE, stringValue(claims.get("utype")))
                        .header(HEADER_TOKEN_VERSION, stringValue(claims.get("ver")))
                        .build();
                return chain.filter(exchange.mutate().request(mutated).build());
            } catch (ExpiredJwtException e) {
                if (!permit) {
                    return unauthorized(exchange, 10002, "登录已过期，请重新登录");
                }
            } catch (Exception e) {
                if (!permit) {
                    log.warn("JWT 解析失败: {}", e.getMessage());
                    return unauthorized(exchange, 10001, "登录凭证无效");
                }
            }
        }

        if (permit) {
            return chain.filter(exchange.mutate().request(withTrace(request, traceId).build()).build());
        }
        return unauthorized(exchange, 10001, "未登录或登录已失效");
    }

    /**
     * 剔除客户端可能伪造的身份头，只信任网关解析结果
     */
    private ServerHttpRequest.Builder withTrace(ServerHttpRequest request, String traceId) {
        return request.mutate()
                .headers(headers -> {
                    headers.remove(HEADER_USER_ID);
                    headers.remove(HEADER_TENANT_ID);
                    headers.remove(HEADER_USER_TYPE);
                    headers.remove(HEADER_TOKEN_VERSION);
                    headers.set(HEADER_TRACE_ID, traceId);
                });
    }

    private boolean isPermitAll(ServerHttpRequest request, String path) {
        if (properties.getPermitAll().stream().anyMatch(p -> MATCHER.match(p, path))) {
            return true;
        }
        return HttpMethod.GET.equals(request.getMethod())
                && properties.getAnonymousGet().stream().anyMatch(p -> MATCHER.match(p, path));
    }

    private Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(properties.getJwtSecret().getBytes(StandardCharsets.UTF_8));
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, int code, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":" + code + ",\"message\":\"" + message
                + "\",\"data\":null,\"traceId\":\"" + response.getHeaders().getFirst(HEADER_TRACE_ID) + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}