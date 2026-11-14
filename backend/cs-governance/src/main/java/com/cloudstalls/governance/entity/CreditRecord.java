package com.cloudstalls.governance.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 信用流水：每条事件都可追溯
 */
@Data
@TableName("t_credit_record")
public class CreditRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long stallId;
    private String ruleCode;
    private Integer scoreDelta;
    private Integer scoreAfter;
    private String bizType;
    private String bizId;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}