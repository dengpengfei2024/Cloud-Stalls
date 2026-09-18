package com.cloudstalls.common.context;

/**
 * 多租户上下文：MyBatis-Plus 多租户插件从这里取 tenant_id。
 * <p>匿名请求没有租户上下文时回落到默认租户，保证 C 端浏览接口可用。</p>
 */
public final class TenantContext {

    /** 开发期默认租户：演示数据都挂在 1 号租户下 */
    public static final long DEFAULT_TENANT_ID = 1L;

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long tenantId) {
        HOLDER.set(tenantId);
    }

    public static Long getTenantId() {
        Long tenantId = HOLDER.get();
        return tenantId == null ? DEFAULT_TENANT_ID : tenantId;
    }

    public static void clear() {
        HOLDER.remove();
    }
}