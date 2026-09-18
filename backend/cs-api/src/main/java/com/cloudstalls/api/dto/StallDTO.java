package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 摊位跨服务视图
 */
@Data
public class StallDTO implements Serializable {

    private Long id;
    private Long tenantId;
    private Long marketId;
    private Long zoneId;
    private Long ownerUserId;
    private String code;
    private String name;
    private String category;
    private String cover;
    private String intro;
    private Integer status;
    private Integer creditScore;
    private Integer subscriptionType;
    private LocalDateTime subscriptionExpire;
    private String marketName;
    private BigDecimal attendanceRate;
}