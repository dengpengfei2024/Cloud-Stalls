package com.cloudstalls.marketing.service;

import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.dto.RankItemDTO;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.util.RedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 热销榜：支付成功时 ZINCRBY 累加，查询走 ZSet 倒序
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RankService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final StringRedisTemplate stringRedisTemplate;
    private final StallClient stallClient;

    public void increase(Long stallId, int score) {
        if (stallId == null) {
            return;
        }
        String key = RedisKeys.rankHot(LocalDate.now().format(DATE_FMT));
        stringRedisTemplate.opsForZSet().incrementScore(key, String.valueOf(stallId), score);
        stringRedisTemplate.expire(key, Duration.ofDays(2));
        // 信用榜：分值来自摊位信用分，这里只做热度榜
    }

    public List<RankItemDTO> hotRank(String date, int limit) {
        String day = date == null ? LocalDate.now().format(DATE_FMT) : date.replace("-", "");
        int top = Math.min(Math.max(limit, 1), 50);
        Set<ZSetOperations.TypedTuple<String>> tuples = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(RedisKeys.rankHot(day), 0, top - 1);
        List<RankItemDTO> result = new ArrayList<>();
        if (tuples == null) {
            return result;
        }
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            Long stallId = Long.valueOf(tuple.getValue());
            RankItemDTO item = new RankItemDTO(stallId, tuple.getScore() == null ? 0 : tuple.getScore());
            try {
                StallDTO stall = FeignResults.require(stallClient.getStall(stallId));
                item.setStallName(stall == null ? null : stall.getName());
            } catch (Exception e) {
                log.debug("榜单摊位信息查询失败 stallId={}", stallId);
            }
            result.add(item);
        }
        return result;
    }
}