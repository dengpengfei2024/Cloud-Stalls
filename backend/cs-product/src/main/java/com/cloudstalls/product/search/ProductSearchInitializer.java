package com.cloudstalls.product.search;

import com.cloudstalls.product.config.SearchProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 启动后异步重建商品索引，避免阻塞服务注册。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductSearchInitializer implements ApplicationRunner {

    private final SearchProperties properties;
    private final ProductSearchService searchService;

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isEnabled()) {
            log.info("ES 搜索未启用，跳过索引预热");
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                TimeUnit.SECONDS.sleep(5);
                searchService.reindexAll();
            } catch (Exception e) {
                log.warn("商品索引预热失败（不影响启动）: {}", e.getMessage());
            }
        });
    }
}