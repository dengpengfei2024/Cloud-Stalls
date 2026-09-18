package com.cloudstalls.common.web;

import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.context.LoginUser;
import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.context.UserType;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.common.util.RedisKeys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 用户上下文拦截器：
 * 1. 网关验签后透传 X-User-Id / X-Tenant-Id / X-User-Type / X-Token-Version；
 * 2. 服务内校验 token 版本号，实现"登出即失效"；
 * 3. /internal/** 只允许携带内部令牌的服务间调用；
 * 4. 按 /admin、/merchant 做粗粒度角色校验（细粒度数据权限在 Service 内做）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserContextInterceptor implements HandlerInterceptor {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_TENANT_ID = "X-Tenant-Id";
    public static final String HEADER_USER_TYPE = "X-User-Type";
    public static final String HEADER_TOKEN_VERSION = "X-Token-Version";
    public static final String HEADER_INTERNAL_TOKEN = "X-Internal-Token";

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private final AuthProperties authProperties;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();

        // 内部接口：只认内部令牌，不解析用户，但需要透传租户上下文
        if (path.startsWith("/internal/") || path.contains("/internal/")) {
            String internalToken = request.getHeader(HEADER_INTERNAL_TOKEN);
            if (!authProperties.getInternalToken().equals(internalToken)) {
                throw new BizException(ErrorCode.FORBIDDEN, "非法内部调用");
            }
            String tenantHeader = request.getHeader(HEADER_TENANT_ID);
            if (StringUtils.hasText(tenantHeader)) {
                TenantContext.set(Long.valueOf(tenantHeader));
            }
            return true;
        }

        String userIdHeader = request.getHeader(HEADER_USER_ID);
        if (StringUtils.hasText(userIdHeader)) {
            LoginUser loginUser = buildLoginUser(request, userIdHeader);
            UserContext.set(loginUser);
            TenantContext.set(loginUser.tenantId());
            verifyTokenVersion(loginUser);
        }

        if (isPermitAll(path) || isAnonymousGet(request, path)) {
            return true;
        }

        if (UserContext.getUserId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        checkRole(path);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
        TenantContext.clear();
    }

    private LoginUser buildLoginUser(HttpServletRequest request, String userIdHeader) {
        try {
            Long userId = Long.valueOf(userIdHeader);
            Long tenantId = parseLong(request.getHeader(HEADER_TENANT_ID));
            Integer userType = parseInt(request.getHeader(HEADER_USER_TYPE));
            Integer tokenVersion = parseInt(request.getHeader(HEADER_TOKEN_VERSION));
            return new LoginUser(userId, tenantId, userType, tokenVersion);
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户上下文非法");
        }
    }

    /**
     * token 版本号校验：登出时 INCR auth:token:{userId}，旧 token 立即失效。
     */
    private void verifyTokenVersion(LoginUser loginUser) {
        if (loginUser.tokenVersion() == null) {
            return;
        }
        String value = stringRedisTemplate.opsForValue().get(RedisKeys.tokenVersion(loginUser.userId()));
        int current = value == null ? 0 : Integer.parseInt(value);
        if (current != loginUser.tokenVersion()) {
            throw new BizException(ErrorCode.TOKEN_EXPIRED);
        }
    }

    private void checkRole(String path) {
        Integer userType = UserContext.getUserType();
        if (path.startsWith("/api/v1/admin")) {
            if (userType == null || (userType != UserType.PLATFORM && userType != UserType.ADMIN)) {
                throw new BizException(ErrorCode.FORBIDDEN, "需要管理端权限");
            }
            return;
        }
        if (path.startsWith("/api/v1/merchant")) {
            // 入驻申请允许任意已登录用户（消费者可申请成为摊主）
            if (path.startsWith("/api/v1/merchant/apply")) {
                return;
            }
            if (userType == null || userType != UserType.OWNER) {
                throw new BizException(ErrorCode.FORBIDDEN, "需要摊主权限");
            }
        }
    }

    private boolean isPermitAll(String path) {
        return authProperties.getPermitAllPaths().stream().anyMatch(pattern -> MATCHER.match(pattern, path));
    }

    private boolean isAnonymousGet(HttpServletRequest request, String path) {
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        return authProperties.getAnonymousGetPaths().stream().anyMatch(pattern -> MATCHER.match(pattern, path));
    }

    private Long parseLong(String value) {
        return StringUtils.hasText(value) ? Long.valueOf(value) : null;
    }

    private Integer parseInt(String value) {
        return StringUtils.hasText(value) ? Integer.valueOf(value) : null;
    }
}