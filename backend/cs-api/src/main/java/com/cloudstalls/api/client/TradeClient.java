package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.RevenuePointDTO;
import com.cloudstalls.api.dto.TradeStatsDTO;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 交易服务内部接口：看板聚合用
 */
@FeignClient(name = "cs-trade", path = "/internal", fallbackFactory = TradeClientFallback.class)
public interface TradeClient {

    @GetMapping("/orders/stats")
    Result<TradeStatsDTO> stats(@RequestParam("date") String date,
                                @RequestParam(value = "marketId", required = false) Long marketId);

    @GetMapping("/orders/revenue-trend")
    Result<List<RevenuePointDTO>> revenueTrend(@RequestParam("days") int days,
                                               @RequestParam(value = "marketId", required = false) Long marketId);
}