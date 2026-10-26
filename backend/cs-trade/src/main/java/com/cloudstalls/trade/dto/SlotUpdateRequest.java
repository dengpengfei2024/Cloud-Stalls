package com.cloudstalls.trade.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class SlotUpdateRequest {

    @Min(value = 1, message = "产能至少为 1")
    private Integer capacity;

    /** 1 开放 0 关闭 */
    private Integer status;
}