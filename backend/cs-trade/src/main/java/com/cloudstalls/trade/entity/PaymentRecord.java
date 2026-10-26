package com.cloudstalls.trade.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_payment_record")
public class PaymentRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    /** WECHAT / ALIPAY / MOCK */
    private String channel;
    private String tradeNo;
    private BigDecimal amount;
    /** 0待支付 1成功 2失败 3已退款 */
    private Integer status;
    private LocalDateTime callbackTime;
    private String raw;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}