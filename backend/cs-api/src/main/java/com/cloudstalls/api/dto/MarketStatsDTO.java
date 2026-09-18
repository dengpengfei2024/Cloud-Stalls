package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 摊位经营统计（看板用）
 */
@Data
public class MarketStatsDTO implements Serializable {

    private Long marketId;
    private String date;
    private long stallCount;
    private long openStallCount;
    private BigDecimal attendanceRate = BigDecimal.ZERO;
    /** HyperLogLog 估算客流，仅作趋势 */
    private long uv;
}