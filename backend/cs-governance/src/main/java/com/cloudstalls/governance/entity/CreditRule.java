package com.cloudstalls.governance.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 信用规则：事件类型 -> 分值变化，可配置
 */
@Data
@TableName("t_credit_rule")
public class CreditRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    /** ATTENDANCE / COMPLAINT / ONTIME / INSPECTION */
    private String eventType;
    private Integer scoreDelta;
    private Integer enabled;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}