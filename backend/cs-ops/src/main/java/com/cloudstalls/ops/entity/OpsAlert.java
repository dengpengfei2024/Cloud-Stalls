package com.cloudstalls.ops.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_ops_alert")
public class OpsAlert {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String alertType;
    /** 1 提示 2 警告 3 严重 */
    private Integer level;
    private String content;
    /** 0 待处理 1 已认领 2 已忽略 */
    private Integer status;
    private LocalDateTime ackTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}