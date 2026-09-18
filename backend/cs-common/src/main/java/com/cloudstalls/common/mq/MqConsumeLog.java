package com.cloudstalls.common.mq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 消息消费去重表：同一 msgId + consumer 只处理一次
 */
@Data
@TableName("t_mq_consume_log")
public class MqConsumeLog implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String msgId;

    private String consumer;

    private LocalDateTime consumeTime;
}