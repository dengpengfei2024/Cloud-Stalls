package com.cloudstalls.market.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplyRequest {

    @NotNull(message = "市集不能为空")
    private Long marketId;

    @NotBlank(message = "摊位名称不能为空")
    private String stallName;

    private String category;

    private String contactPhone;

    /** 材料说明/图片地址，实际项目可存 JSON */
    private String material;
}