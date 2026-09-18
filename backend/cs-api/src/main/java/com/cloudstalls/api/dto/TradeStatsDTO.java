package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class TradeStatsDTO implements Serializable {

    private String date;
    private long orderCount;
    private long paidOrderCount;
    private long canceledOrderCount;
    private BigDecimal paidAmount = BigDecimal.ZERO;

    public static TradeStatsDTO empty(String date) {
        TradeStatsDTO dto = new TradeStatsDTO();
        dto.setDate(date);
        dto.setPaidAmount(BigDecimal.ZERO);
        return dto;
    }
}