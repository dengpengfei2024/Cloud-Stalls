package com.cloudstalls.market.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class LeaveRequest {

    @NotNull(message = "请假日期不能为空")
    private LocalDate date;

    private String reason;
}