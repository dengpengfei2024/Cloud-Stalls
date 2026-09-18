package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalTime;

@Data
public class MarketDTO implements Serializable {

    private Long id;
    private Long tenantId;
    private String name;
    private String address;
    private LocalTime openTime;
    private LocalTime closeTime;
    private String cover;
    private String intro;
    private Integer status;
}