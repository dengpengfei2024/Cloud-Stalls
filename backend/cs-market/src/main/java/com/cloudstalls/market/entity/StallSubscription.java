package com.cloudstalls.market.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 套餐订阅流水
 */
@Data
@TableName("t_stall_subscription")
public class StallSubscription {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long stallId;
    /** 1 展示版 2 经营版 */
    private Integer packageType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal amount;
    /** 1 生效 0 失效 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}