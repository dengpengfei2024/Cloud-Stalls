package com.cloudstalls.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.api.event.CreditEvent;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.common.util.RedisKeys;
import com.cloudstalls.market.config.MqConfig;
import com.cloudstalls.market.dto.AttendanceDayVO;
import com.cloudstalls.market.entity.Stall;
import com.cloudstalls.market.entity.StallAttendance;
import com.cloudstalls.market.mapper.StallAttendanceMapper;
import com.cloudstalls.market.mapper.StallMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 出摊管理：
 * 1. t_stall_attendance 记录明细；
 * 2. Redis Bitmap 按"市集 × 月"压缩存储出勤，offset = (day-1)*stallCount + stallIndex；
 * 3. 打卡后写"今日出摊"状态缓存，供 C 端详情页快速读取；
 * 4. 发信用事件，由治理服务异步算分。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final StallAttendanceMapper attendanceMapper;
    private final StallMapper stallMapper;
    private final StallService stallService;
    private final StringRedisTemplate stringRedisTemplate;
    private final RedissonClient redissonClient;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    @Transactional(rollbackFor = Exception.class)
    public AttendanceDayVO checkIn(Long userId) {
        Stall stall = stallService.requireByOwner(userId);
        LocalDate today = LocalDate.now();
        RLock lock = redissonClient.getLock("lock:attendance:" + stall.getId() + ":" + today);
        boolean locked = false;
        try {
            locked = lock.tryLock(2, 10, TimeUnit.SECONDS);
            if (!locked) {
                throw new BizException(ErrorCode.REPEAT_SUBMIT, "操作过于频繁，请稍后再试");
            }
            StallAttendance record = attendanceMapper.selectOne(Wrappers.<StallAttendance>lambdaQuery()
                    .eq(StallAttendance::getStallId, stall.getId())
                    .eq(StallAttendance::getWorkDate, today)
                    .last("LIMIT 1"));
            if (record == null) {
                record = new StallAttendance();
                record.setMarketId(stall.getMarketId());
                record.setStallId(stall.getId());
                record.setWorkDate(today);
                record.setCheckInTime(LocalDateTime.now());
                record.setStatus(1);
                record.setSource(1);
                attendanceMapper.insert(record);
            } else if (record.getStatus() == null || record.getStatus() != 1) {
                record.setCheckInTime(LocalDateTime.now());
                record.setStatus(1);
                record.setSource(1);
                attendanceMapper.updateById(record);
            }

            markBitmap(stall, today, true);
            markOpenCache(stall.getId(), today);
            publishCreditEvent(stall.getId(), today);
            return toVO(record);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(ErrorCode.SYSTEM_ERROR, "打卡被中断");
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public AttendanceDayVO leave(Long userId, LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不能为过去的日期请假");
        }
        Stall stall = stallService.requireByOwner(userId);
        StallAttendance record = attendanceMapper.selectOne(Wrappers.<StallAttendance>lambdaQuery()
                .eq(StallAttendance::getStallId, stall.getId())
                .eq(StallAttendance::getWorkDate, date)
                .last("LIMIT 1"));
        if (record == null) {
            record = new StallAttendance();
            record.setMarketId(stall.getMarketId());
            record.setStallId(stall.getId());
            record.setWorkDate(date);
            record.setStatus(2);
            record.setSource(1);
            attendanceMapper.insert(record);
        } else {
            record.setStatus(2);
            record.setSource(1);
            attendanceMapper.updateById(record);
        }
        markBitmap(stall, date, false);
        stringRedisTemplate.delete(RedisKeys.stallOpen(stall.getId(), date.toString()));
        return toVO(record);
    }

    public List<AttendanceDayVO> calendar(Long userId, YearMonth month) {
        Stall stall = stallService.requireByOwner(userId);
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        List<StallAttendance> records = attendanceMapper.selectList(Wrappers.<StallAttendance>lambdaQuery()
                .eq(StallAttendance::getStallId, stall.getId())
                .between(StallAttendance::getWorkDate, start, end)
                .orderByAsc(StallAttendance::getWorkDate));
        List<AttendanceDayVO> list = new ArrayList<>();
        for (StallAttendance record : records) {
            list.add(toVO(record));
        }
        return list;
    }

    /**
     * Bitmap：offset = (day - 1) * 市集摊位总数 + 摊位在集内的下标
     */
    private void markBitmap(Stall stall, LocalDate date, boolean present) {
        Long stallCount = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getMarketId, stall.getMarketId()));
        if (stallCount == null || stallCount <= 0) {
            return;
        }
        Long index = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getMarketId, stall.getMarketId())
                .le(Stall::getId, stall.getId()));
        long offset = (long) (date.getDayOfMonth() - 1) * stallCount + Math.max(0, index - 1);
        String key = RedisKeys.attendance(stall.getMarketId(),
                YearMonth.from(date).toString().replace("-", ""));
        stringRedisTemplate.opsForValue().setBit(key, offset, present);
        stringRedisTemplate.expire(key, Duration.ofDays(400));
    }

    private void markOpenCache(Long stallId, LocalDate date) {
        LocalDateTime now = LocalDateTime.now();
        Duration ttl = Duration.between(now, date.plusDays(1).atStartOfDay());
        if (ttl.isNegative() || ttl.isZero()) {
            ttl = Duration.ofSeconds(1);
        }
        stringRedisTemplate.opsForValue().set(RedisKeys.stallOpen(stallId, date.toString()), "1", ttl);
    }

    private void publishCreditEvent(Long stallId, LocalDate date) {
        try {
            CreditEvent event = new CreditEvent();
            event.setTenantId(TenantContext.getTenantId());
            event.setStallId(stallId);
            event.setRuleCode("ATTENDANCE");
            event.setBizType("ATTENDANCE");
            event.setBizId("attendance:" + stallId + ":" + date);
            event.setRemark("出摊打卡");
            Message message = MessageBuilder.withBody(objectMapper.writeValueAsBytes(event))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .setMessageId(UUID.randomUUID().toString().replace("-", ""))
                    .setHeader("msgType", "credit.event")
                    .build();
            rabbitTemplate.send(MqConfig.CREDIT_EXCHANGE, MqConfig.CREDIT_ROUTING_KEY, message);
        } catch (Exception e) {
            // 信用事件是旁路能力，不能影响打卡主流程
            log.warn("发送信用事件失败: stallId={}, date={}", stallId, date, e);
        }
    }

    private AttendanceDayVO toVO(StallAttendance record) {
        AttendanceDayVO vo = new AttendanceDayVO();
        vo.setDate(record.getWorkDate());
        vo.setStatus(record.getStatus());
        vo.setCheckInTime(record.getCheckInTime());
        return vo;
    }
}