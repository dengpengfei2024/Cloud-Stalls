package com.cloudstalls.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductSaveRequest {

    private Long categoryId;

    @NotBlank(message = "商品名称不能为空")
    private String name;

    private String cover;

    private List<String> images;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    private BigDecimal price;

    private BigDecimal originPrice;

    private String unit;

    private String intro;

    /** 日限售，0 表示不限 */
    private Integer dailyLimit;

    private Integer sort;

    private Integer status;
}