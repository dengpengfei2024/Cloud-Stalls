package com.cloudstalls.common.context;

/**
 * 登录用户上下文（由网关注入请求头，服务内拦截器解析）
 *
 * @param userId       用户 ID
 * @param tenantId     租户 ID（平台超管可能为空）
 * @param userType     1 平台管理 / 2 运营方管理 / 3 摊主 / 4 消费者
 * @param tokenVersion 令牌版本号，登出后自增使旧 token 失效
 */
public record LoginUser(Long userId, Long tenantId, Integer userType, Integer tokenVersion) {
}