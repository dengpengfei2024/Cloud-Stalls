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
 * 资金流水：每笔支付成功入账、每笔退款成功出账都留痕。
 */
@Data
@TableName("t_fund_flow")
public class FundFlow {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tenantId;
    private String flowNo;
    private String orderNo;
    private Long userId;
    private Long stallId;
    private Long marketId;
    /** 1支付入账 2退款出账 */
    private Integer type;
    /** 1收入 2支出 */
    private Integer direction;
    private BigDecimal amount;
    private String channel;
    private Integer status;
    private String bizNo;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}