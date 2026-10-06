package com.cloudstalls.market.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_market")
public class Market extends BaseEntity {

    private String name;
    private String address;
    private LocalTime openTime;
    private LocalTime closeTime;
    private String cover;
    private String intro;
    private Integer status;
}