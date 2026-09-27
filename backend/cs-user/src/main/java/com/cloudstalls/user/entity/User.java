package com.cloudstalls.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 统一账号：1 平台管理 / 2 运营方管理 / 3 摊主 / 4 消费者
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user")
public class User extends BaseEntity {

    private Long tenantId;

    private String phone;

    private String nickname;

    private String avatar;

    private Integer userType;

    private Integer status;
}