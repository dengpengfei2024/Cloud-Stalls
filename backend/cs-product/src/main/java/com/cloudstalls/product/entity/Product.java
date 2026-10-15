package com.cloudstalls.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product")
public class Product extends BaseEntity {

    private Long stallId;
    private Long categoryId;
    private String name;
    private String cover;
    private String images;
    private BigDecimal price;
    private BigDecimal originPrice;
    private String unit;
    private String intro;
    private Integer dailyLimit;
    private Integer sort;
    private Integer status;
}