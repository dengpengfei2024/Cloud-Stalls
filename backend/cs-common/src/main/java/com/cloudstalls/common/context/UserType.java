package com.cloudstalls.common.context;

/**
 * 用户类型字典：与 t_user.user_type 对齐
 */
public final class UserType {

    public static final int PLATFORM = 1;
    public static final int ADMIN = 2;
    public static final int OWNER = 3;
    public static final int CONSUMER = 4;

    private UserType() {
    }
}