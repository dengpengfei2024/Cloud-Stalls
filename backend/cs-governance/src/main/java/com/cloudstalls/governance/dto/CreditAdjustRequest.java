package com.cloudstalls.governance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreditAdjustRequest {

    @NotNull(message = "摊位不能为空")
    private Long stallId;

    @NotNull(message = "分值不能为空")
    private Integer delta;

    private String remark;
}