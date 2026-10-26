package com.cloudstalls.trade.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class SlotVO {

    private Long id;
    private Long stallId;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Integer capacity;
    private Integer sold;
    private Integer remain;
    private Integer status;
}