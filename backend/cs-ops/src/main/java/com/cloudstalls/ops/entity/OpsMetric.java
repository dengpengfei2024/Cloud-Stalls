package com.cloudstalls.ops.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_ops_metric")
public class OpsMetric {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String metricName;
    private BigDecimal metricValue;
    private String tags;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime collectTime;
}