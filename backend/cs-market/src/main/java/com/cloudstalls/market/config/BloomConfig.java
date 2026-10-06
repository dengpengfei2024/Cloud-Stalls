package com.cloudstalls.market.config;

import com.cloudstalls.common.util.RedisKeys;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 摊位布隆过滤器：挡住必然不存在的 ID，防止缓存穿透。
 * 误判率 1%，容量 10 万，放在 Redis 中可多实例共享。
 */
@Configuration
public class BloomConfig {

    @Bean
    public RBloomFilter<Long> stallBloomFilter(RedissonClient redissonClient) {
        RBloomFilter<Long> filter = redissonClient.getBloomFilter(RedisKeys.bloomStall());
        filter.tryInit(100_000L, 0.01);
        return filter;
    }
}