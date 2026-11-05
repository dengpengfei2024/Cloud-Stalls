package com.cloudstalls.marketing.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponSaveRequest {

    @NotBlank(message = "券名称不能为空")
    private String name;

    /** 1 满减 2 折扣 */
    @NotNull(message = "券类型不能为空")
    private Integer type;

    private BigDecimal thresholdAmount;

    private BigDecimal discountAmount;

    /** 折扣率，如 0.85 */
    private BigDecimal discountRate;

    @Min(value = 1, message = "发行量至少为 1")
    private Integer total;

    private Integer perUserLimit = 1;

    @NotNull(message = "生效时间不能为空")
    private LocalDateTime validStart;

    @NotNull(message = "失效时间不能为空")
    private LocalDateTime validEnd;
}