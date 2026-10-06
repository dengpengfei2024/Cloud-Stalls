package com.cloudstalls.market.dto;

import lombok.Data;

import java.time.LocalTime;

@Data
public class MarketVO {

    private Long id;
    private String name;
    private String address;
    private LocalTime openTime;
    private LocalTime closeTime;
    private String cover;
    private String intro;
    private Integer status;
    private long stallCount;
    private long openStallCount;
}