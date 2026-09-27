package com.cloudstalls.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户（市集运营方）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_tenant")
public class Tenant extends BaseEntity {

    private String name;

    private String contact;

    private String phone;

    private Integer status;
}