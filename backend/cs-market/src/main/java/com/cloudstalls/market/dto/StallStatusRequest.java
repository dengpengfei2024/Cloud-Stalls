package com.cloudstalls.market.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StallStatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status;
}