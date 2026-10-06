package com.cloudstalls.market.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.market.entity.Stall;
import com.cloudstalls.market.mapper.StallMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时预热摊位布隆过滤器；新增摊位时再增量写入
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StallBloomInitializer implements ApplicationRunner {

    private final StallMapper stallMapper;
    private final RBloomFilter<Long> stallBloomFilter;

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<Long> ids = stallMapper.selectAllIds();
            ids.forEach(stallBloomFilter::add);
            log.info("摊位布隆过滤器预热完成，共 {} 条", ids.size());
        } catch (Exception e) {
            log.warn("摊位布隆过滤器预热失败，不影响启动", e);
        }
    }
}