package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class RevenuePointDTO implements Serializable {

    private String date;
    private BigDecimal amount = BigDecimal.ZERO;
    private long orderCount;
}