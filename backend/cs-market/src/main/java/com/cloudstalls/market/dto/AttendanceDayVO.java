package com.cloudstalls.market.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AttendanceDayVO {

    private LocalDate date;
    private Integer status;
    private LocalDateTime checkInTime;
}