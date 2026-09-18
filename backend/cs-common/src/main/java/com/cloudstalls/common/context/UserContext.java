package com.cloudstalls.common.context;

/**
 * 当前登录用户（ThreadLocal）
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.userId();
    }

    public static Integer getUserType() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.userType();
    }

    public static Long getTenantId() {
        LoginUser user = HOLDER.get();
        if (user == null || user.tenantId() == null) {
            return TenantContext.getTenantId();
        }
        return user.tenantId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}