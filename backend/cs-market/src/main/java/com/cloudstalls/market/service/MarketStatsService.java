package com.cloudstalls.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.api.dto.MarketStatsDTO;
import com.cloudstalls.common.util.RedisKeys;
import com.cloudstalls.market.entity.Stall;
import com.cloudstalls.market.entity.StallAttendance;
import com.cloudstalls.market.mapper.StallAttendanceMapper;
import com.cloudstalls.market.mapper.StallMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 市集经营统计：出摊率来自出勤表，客流来自 HyperLogLog 估算
 */
@Service
@RequiredArgsConstructor
public class MarketStatsService {

    private final StallMapper stallMapper;
    private final StallAttendanceMapper attendanceMapper;
    private final StringRedisTemplate stringRedisTemplate;

    public MarketStatsDTO stats(Long marketId, LocalDate date) {
        MarketStatsDTO dto = new MarketStatsDTO();
        dto.setMarketId(marketId);
        dto.setDate(date.toString());
        long stallCount = stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getMarketId, marketId));
        long openCount = attendanceMapper.selectCount(Wrappers.<StallAttendance>lambdaQuery()
                .eq(StallAttendance::getMarketId, marketId)
                .eq(StallAttendance::getWorkDate, date)
                .eq(StallAttendance::getStatus, 1));
        dto.setStallCount(stallCount);
        dto.setOpenStallCount(openCount);
        dto.setAttendanceRate(stallCount == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(openCount * 100.0 / stallCount).setScale(2, RoundingMode.HALF_UP));

        Long uv = stringRedisTemplate.opsForHyperLogLog()
                .size(RedisKeys.uvMarket(marketId, date.toString().replace("-", "")));
        dto.setUv(uv == null ? 0 : uv);
        return dto;
    }

    /**
     * 客流趋势：HyperLogLog 按天估算，误差约 0.81%，只做趋势展示
     */
    public List<Map<String, Object>> uvTrend(Long marketId, int days) {
        int span = Math.min(Math.max(days, 1), 30);
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = span - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            Long uv = stringRedisTemplate.opsForHyperLogLog()
                    .size(RedisKeys.uvMarket(marketId, date.toString().replace("-", "")));
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", date.toString());
            point.put("uv", uv == null ? 0 : uv);
            result.add(point);
        }
        return result;
    }
}