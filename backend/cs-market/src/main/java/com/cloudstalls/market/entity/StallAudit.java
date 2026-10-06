package com.cloudstalls.market.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入驻审核单
 */
@Data
@TableName("t_stall_audit")
public class StallAudit {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long marketId;
    private Long applyUserId;
    private String stallName;
    private String category;
    private String contactPhone;
    private String material;
    /** 0 待审 1 通过 2 驳回 */
    private Integer status;
    private String remark;
    private LocalDateTime auditTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}