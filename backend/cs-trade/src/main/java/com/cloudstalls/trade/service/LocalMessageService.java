package com.cloudstalls.trade.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.trade.entity.LocalMessage;
import com.cloudstalls.trade.mapper.LocalMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 本地消息表：和业务同事务落库，投递结果回写状态
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocalMessageService {

    private static final int MAX_RETRY = 10;

    private final LocalMessageMapper localMessageMapper;

    public LocalMessage create(String exchange, String routingKey, String payload) {
        LocalMessage message = new LocalMessage();
        message.setMsgId(UUID.randomUUID().toString().replace("-", ""));
        message.setExchange(exchange);
        message.setRoutingKey(routingKey);
        message.setPayload(payload);
        message.setStatus(0);
        message.setRetryCount(0);
        message.setNextRetryTime(LocalDateTime.now());
        return message;
    }

    public void save(LocalMessage message) {
        localMessageMapper.insert(message);
    }

    public void markConfirmed(String msgId) {
        localMessageMapper.update(null, Wrappers.<LocalMessage>lambdaUpdate()
                .eq(LocalMessage::getMsgId, msgId)
                .set(LocalMessage::getStatus, 1)
                .set(LocalMessage::getUpdateTime, LocalDateTime.now()));
    }

    public void markFailed(String msgId, String cause) {
        log.error("消息投递失败 msgId={}, cause={}", msgId, cause);
        localMessageMapper.update(null, Wrappers.<LocalMessage>lambdaUpdate()
                .eq(LocalMessage::getMsgId, msgId)
                .set(LocalMessage::getStatus, 2)
                .set(LocalMessage::getUpdateTime, LocalDateTime.now()));
    }

    public void scheduleRetry(String msgId) {
        LocalMessage message = localMessageMapper.selectOne(Wrappers.<LocalMessage>lambdaQuery()
                .eq(LocalMessage::getMsgId, msgId).last("LIMIT 1"));
        if (message == null) {
            return;
        }
        int retry = message.getRetryCount() == null ? 0 : message.getRetryCount();
        if (retry >= MAX_RETRY) {
            markFailed(msgId, "超过最大重试次数");
            return;
        }
        localMessageMapper.update(null, Wrappers.<LocalMessage>lambdaUpdate()
                .eq(LocalMessage::getMsgId, msgId)
                .set(LocalMessage::getRetryCount, retry + 1)
                // 指数退避：10s * 2^n，最长 5 分钟
                .set(LocalMessage::getNextRetryTime,
                        LocalDateTime.now().plusSeconds(Math.min(300, 10L << Math.min(retry, 5))))
                .set(LocalMessage::getUpdateTime, LocalDateTime.now()));
    }

    public List<LocalMessage> pending(int limit) {
        return localMessageMapper.selectList(Wrappers.<LocalMessage>lambdaQuery()
                .eq(LocalMessage::getStatus, 0)
                .le(LocalMessage::getNextRetryTime, LocalDateTime.now())
                .orderByAsc(LocalMessage::getId)
                .last("LIMIT " + limit));
    }
}