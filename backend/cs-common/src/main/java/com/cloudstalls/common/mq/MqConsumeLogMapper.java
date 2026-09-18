package com.cloudstalls.common.mq;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MqConsumeLogMapper extends BaseMapper<MqConsumeLog> {

    /**
     * INSERT IGNORE 依赖 uk_msg_consumer 唯一键：
     * 返回 1 表示首次消费，返回 0 表示重复消息。
     */
    @Insert("INSERT IGNORE INTO t_mq_consume_log(msg_id, consumer, consume_time) "
            + "VALUES(#{msgId}, #{consumer}, NOW())")
    int insertIgnore(@Param("msgId") String msgId, @Param("consumer") String consumer);
}