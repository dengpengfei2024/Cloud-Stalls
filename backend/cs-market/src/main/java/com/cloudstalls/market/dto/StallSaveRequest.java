package com.cloudstalls.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class StallSaveRequest {

    @NotNull(message = "所属市集不能为空")
    private Long marketId;

    private Long zoneId;

    private Long ownerUserId;

    /** 不传则由系统生成 */
    private String code;

    @NotBlank(message = "摊位名称不能为空")
    private String name;

    private String category;

    private String cover;

    private List<String> images;

    private String intro;

    private Integer status;

    private Integer subscriptionType;
}