package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class ProductDTO implements Serializable {

    private Long id;
    private Long tenantId;
    private Long stallId;
    private Long categoryId;
    private String name;
    private String cover;
    private BigDecimal price;
    private String unit;
    private String intro;
    private Integer dailyLimit;
    private Integer status;
}