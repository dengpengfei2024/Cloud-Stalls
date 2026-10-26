package com.cloudstalls.trade.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class SlotSaveRequest {

    @NotNull(message = "日期不能为空")
    private LocalDate slotDate;

    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalTime endTime;

    @NotNull(message = "产能不能为空")
    @Min(value = 1, message = "产能至少为 1")
    private Integer capacity;
}