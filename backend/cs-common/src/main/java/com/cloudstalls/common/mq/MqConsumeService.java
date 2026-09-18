package com.cloudstalls.common.mq;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 消费幂等服务：所有 MQ 消费者在处理业务前先调用 tryConsume
 */
@Service
@RequiredArgsConstructor
public class MqConsumeService {

    private final MqConsumeLogMapper mqConsumeLogMapper;

    /**
     * @return true 首次消费（可继续业务）；false 重复消息（直接 ack 丢弃）
     */
    public boolean tryConsume(String msgId, String consumer) {
        if (msgId == null || msgId.isBlank()) {
            return true;
        }
        return mqConsumeLogMapper.insertIgnore(msgId, consumer) > 0;
    }
}