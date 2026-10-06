package com.cloudstalls.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;

@Data
public class MarketSaveRequest {

    @NotBlank(message = "市集名称不能为空")
    @Size(max = 64, message = "市集名称过长")
    private String name;

    @Size(max = 255, message = "地址过长")
    private String address;

    private LocalTime openTime;

    private LocalTime closeTime;

    private String cover;

    private String intro;

    private Integer status;
}