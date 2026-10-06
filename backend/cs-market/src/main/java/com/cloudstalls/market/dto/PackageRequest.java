package com.cloudstalls.market.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 套餐开通/续费：本期只做功能开关，不做配额计费
 */
@Data
public class PackageRequest {

    /** 1 展示版 2 经营版 */
    private Integer subscriptionType = 2;

    @Min(value = 1, message = "至少购买 1 个月")
    private Integer months = 1;
}