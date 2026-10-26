package com.cloudstalls.trade.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 本地消息表（事务性 Outbox）：
 * 消息与业务数据在同一个本地事务里落库，提交后再投递；未确认由定时任务重投。
 */
@Data
@TableName("t_local_message")
public class LocalMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String msgId;
    private String exchange;
    private String routingKey;
    private String payload;
    /** 0 待投递 1 已确认 2 失败 */
    private Integer status;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}