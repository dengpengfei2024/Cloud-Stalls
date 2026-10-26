package com.cloudstalls.trade.service;

import com.cloudstalls.common.util.RedisKeys;
import com.cloudstalls.trade.entity.StallSlot;
import com.cloudstalls.trade.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 分时产能库存：库存 key 在 Redis，DB 的 sold 仅对账
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {

    public static final int SUCCESS = 1;
    public static final int STOCK_EMPTY = 0;
    public static final int NOT_INITIALIZED = -1;
    public static final int OVER_LIMIT = -2;

    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> slotDeductScript;
    private final DefaultRedisScript<Long> slotRestoreScript;
    private final OrderMapper orderMapper;

    /**
     * 初始化库存：capacity - sold - 未支付订单数，TTL 到时段结束后 6 小时。
     * <p>只扣 sold 会漏掉"已预扣但未支付"的订单，Redis 重启后会超卖，因此这里把在途订单也算进去。</p>
     */
    public void initIfAbsent(StallSlot slot) {
        String stockKey = RedisKeys.slotStock(slot.getId());
        int remain = expectedRemain(slot);
        Boolean absent = stringRedisTemplate.opsForValue().setIfAbsent(stockKey, String.valueOf(remain));
        Date expireAt = expireAt(slot);
        stringRedisTemplate.expireAt(stockKey, expireAt);
        stringRedisTemplate.expireAt(RedisKeys.slotUser(slot.getId()), expireAt);
        if (Boolean.TRUE.equals(absent)) {
            log.info("初始化时段库存 slotId={}, remain={}", slot.getId(), remain);
        }
    }

    /**
     * 期望余量 = 产能 - 已售 - 待支付在途
     */
    public int expectedRemain(StallSlot slot) {
        int sold = slot.getSold() == null ? 0 : slot.getSold();
        long unpaid = orderMapper.countUnpaidBySlot(slot.getId());
        return Math.max(0, slot.getCapacity() - sold - (int) unpaid);
    }

    /**
     * @return 1 成功 / 0 库存不足 / -1 未初始化 / -2 超出限购
     */
    public int deduct(Long slotId, Long userId, int quantity, int perUserLimit) {
        Long result = stringRedisTemplate.execute(slotDeductScript,
                List.of(RedisKeys.slotStock(slotId), RedisKeys.slotUser(slotId)),
                String.valueOf(userId), String.valueOf(quantity), String.valueOf(perUserLimit));
        if (result != null && result == SUCCESS) {
            // Hash 在第一次 HINCRBY 时才创建，这里补一次 TTL，避免用户限购计数永久驻留
            String userKey = RedisKeys.slotUser(slotId);
            Long ttl = stringRedisTemplate.getExpire(RedisKeys.slotStock(slotId), TimeUnit.SECONDS);
            if (ttl != null && ttl > 0) {
                stringRedisTemplate.expire(userKey, Duration.ofSeconds(ttl));
            }
        }
        return result == null ? NOT_INITIALIZED : result.intValue();
    }

    /**
     * 回滚库存与限购计数（取消、超时、拒单共用，天然幂等）
     */
    public void restore(Long slotId, Long userId, int quantity) {
        stringRedisTemplate.execute(slotRestoreScript,
                List.of(RedisKeys.slotStock(slotId), RedisKeys.slotUser(slotId)),
                String.valueOf(quantity), String.valueOf(userId));
    }

    /**
     * 产能调整：阈值 delta 直接加到剩余库存上
     */
    public void adjustCapacity(Long slotId, int delta) {
        String key = RedisKeys.slotStock(slotId);
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(key))) {
            stringRedisTemplate.opsForValue().increment(key, delta);
        }
    }

    public int remain(StallSlot slot) {
        String value = stringRedisTemplate.opsForValue().get(RedisKeys.slotStock(slot.getId()));
        if (value == null) {
            return expectedRemain(slot);
        }
        return Integer.parseInt(value);
    }

    private Date expireAt(StallSlot slot) {
        LocalDateTime end = LocalDateTime.of(slot.getSlotDate(), slot.getEndTime()).plusHours(6);
        return Date.from(end.atZone(ZoneId.systemDefault()).toInstant());
    }
}