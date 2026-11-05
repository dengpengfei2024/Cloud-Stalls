package com.cloudstalls.marketing.config;

import io.seata.core.context.RootContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 服务间 Feign 调用带过来的 TX_XID 在这里恢复，保证优惠券分支加入同一个全局事务。
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SeataXidFilter extends OncePerRequestFilter {

    private static final String TX_XID = "TX_XID";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String xid = request.getHeader(TX_XID);
        boolean bound = false;
        try {
            if (StringUtils.hasText(xid) && RootContext.getXID() == null) {
                RootContext.bind(xid);
                bound = true;
            }
        } catch (Exception e) {
            log.warn("绑定 Seata XID 失败: {}", e.getMessage());
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (bound) {
                try {
                    RootContext.unbind();
                } catch (Exception ignored) {
                }
            }
        }
    }
}