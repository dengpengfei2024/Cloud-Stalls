package com.cloudstalls.trade.controller;

import com.cloudstalls.api.dto.RevenuePointDTO;
import com.cloudstalls.api.dto.TradeStatsDTO;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.trade.service.TradeStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 内部统计接口：供治理服务拼装经营看板
 */
@RestController
@RequestMapping("/internal/orders")
@RequiredArgsConstructor
public class InternalTradeController {

    private final TradeStatisticsService statisticsService;

    @GetMapping("/stats")
    public Result<TradeStatsDTO> stats(@RequestParam String date,
                                       @RequestParam(required = false) Long marketId) {
        return Result.ok(statisticsService.stats(date, marketId));
    }

    @GetMapping("/revenue-trend")
    public Result<List<RevenuePointDTO>> revenueTrend(@RequestParam int days,
                                                      @RequestParam(required = false) Long marketId) {
        return Result.ok(statisticsService.trend(days, marketId));
    }
}