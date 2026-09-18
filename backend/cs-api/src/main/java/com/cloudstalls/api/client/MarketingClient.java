package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.RankItemDTO;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 营销服务内部接口：热榜
 */
@FeignClient(name = "cs-marketing", contextId = "marketingClient", path = "/internal",
        fallbackFactory = MarketingClientFallback.class)
public interface MarketingClient {

    @GetMapping("/rank/hot")
    Result<List<RankItemDTO>> hotRank(@RequestParam("date") String date,
                                      @RequestParam(value = "limit", defaultValue = "10") int limit);
}