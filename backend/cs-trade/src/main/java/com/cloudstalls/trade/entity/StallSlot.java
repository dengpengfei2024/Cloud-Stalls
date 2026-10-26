package com.cloudstalls.trade.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 时段产能：库存维度是「摊位 × 日期 × 时段」
 */
@Data
@TableName("t_stall_slot")
public class StallSlot {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long stallId;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    /** 产能上限（单量） */
    private Integer capacity;
    /** 已售，异步校准，实时以 Redis 为准 */
    private Integer sold;
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}