package com.cloudstalls.trade.job;

import com.cloudstalls.trade.config.TradeProperties;
import com.cloudstalls.trade.entity.LocalMessage;
import com.cloudstalls.trade.entity.Order;
import com.cloudstalls.trade.entity.StallSlot;
import com.cloudstalls.trade.mq.OrderEventPublisher;
import com.cloudstalls.trade.service.LocalMessageService;
import com.cloudstalls.trade.service.OrderService;
import com.cloudstalls.trade.service.SlotService;
import com.cloudstalls.trade.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 定时兜底（生产可替换为 XXL-Job）：
 * 1. 超时订单扫描：MQ 延迟消息的兜底；
 * 2. 库存初始化：防止 Redis 重启后库存 Key 丢失；
 * 3. 库存对账：Redis 与 DB 的 sold 差异告警；
 * 4. 本地消息重投。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TradeJob {

    private final OrderService orderService;
    private final SlotService slotService;
    private final StockService stockService;
    private final LocalMessageService localMessageService;
    private final OrderEventPublisher eventPublisher;
    private final TradeProperties tradeProperties;

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void cancelTimeoutOrders() {
        List<Order> candidates = orderService.listTimeoutCandidates(
                (int) tradeProperties.getDelayMinutes(), 100);
        candidates.forEach(order -> {
            try {
                orderService.timeout(order.getOrderNo());
            } catch (Exception e) {
                log.error("超时订单兜底处理失败", e);
            }
        });
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 5_000)
    public void initSlotStock() {
        slotService.listTodayAndFuture().forEach(slot -> {
            try {
                stockService.initIfAbsent(slot);
            } catch (Exception e) {
                log.error("初始化时段库存失败 slotId={}", slot.getId(), e);
            }
        });
    }

    @Scheduled(cron = "0 */5 * * * ?")
    public void reconcileStock() {
        LocalDate today = LocalDate.now();
        for (StallSlot slot : slotService.listTodayAndFuture()) {
            if (!today.equals(slot.getSlotDate())) {
                continue;
            }
            try {
                int redisRemain = stockService.remain(slot);
                int dbRemain = stockService.expectedRemain(slot);
                if (redisRemain != dbRemain) {
                    // 只告警不覆盖：Redis 为准，人工确认后再修
                    log.warn("[库存对账差异] slotId={}, redis={}, db={}", slot.getId(), redisRemain, dbRemain);
                }
            } catch (Exception e) {
                log.error("库存对账失败 slotId={}", slot.getId(), e);
            }
        }
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void retryLocalMessages() {
        for (LocalMessage message : localMessageService.pending(50)) {
            try {
                eventPublisher.publish(message);
            } catch (Exception e) {
                localMessageService.scheduleRetry(message.getMsgId());
            }
        }
    }
}