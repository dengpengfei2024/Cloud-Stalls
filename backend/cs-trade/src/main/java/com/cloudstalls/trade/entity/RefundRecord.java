package com.cloudstalls.trade.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款单：用户申请 -> 商户/平台审核 -> 模拟渠道退款 -> 资金流水。
 */
@Data
@TableName("t_refund_record")
public class RefundRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tenantId;
    private String orderNo;
    private String refundNo;
    private Long userId;
    private Long stallId;
    private BigDecimal amount;
    private String reason;
    /** 0待审核 1退款中 2已退款 3已驳回/已撤销 */
    private Integer status;
    /** 申请退款前的订单状态，驳回时回退 */
    private Integer fromStatus;
    private String channel;
    private String auditRemark;
    private String operator;
    private LocalDateTime applyTime;
    private LocalDateTime auditTime;
    private LocalDateTime refundTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String statusText;
}