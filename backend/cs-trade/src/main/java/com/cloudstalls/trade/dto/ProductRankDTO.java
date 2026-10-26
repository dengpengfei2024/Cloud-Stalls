package com.cloudstalls.trade.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductRankDTO {

    private Long productId;
    private String productName;
    private Long quantity;
    private BigDecimal amount;
}