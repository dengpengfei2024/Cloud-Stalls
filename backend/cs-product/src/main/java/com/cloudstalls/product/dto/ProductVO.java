package com.cloudstalls.product.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductVO {

    private Long id;
    private Long stallId;
    private Long marketId;
    private String stallName;
    private Long categoryId;
    private String name;
    private String cover;
    private List<String> images;
    private BigDecimal price;
    private BigDecimal originPrice;
    private String unit;
    private String intro;
    private Integer dailyLimit;
    private Integer sort;
    private Integer status;
}