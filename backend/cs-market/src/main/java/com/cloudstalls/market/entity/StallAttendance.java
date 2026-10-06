package com.cloudstalls.market.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 出摊记录：uk(stall_id, work_date)
 */
@Data
@TableName("t_stall_attendance")
public class StallAttendance {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long marketId;
    private Long stallId;
    private LocalDate workDate;
    private LocalDateTime checkInTime;
    /** 1 出摊 0 未出摊 2 请假 */
    private Integer status;
    /** 1 打卡 2 系统判定 */
    private Integer source;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}