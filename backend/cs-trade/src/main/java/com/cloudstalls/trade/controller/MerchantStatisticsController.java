package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.trade.dto.ProductRankDTO;
import com.cloudstalls.trade.service.TradeStatisticsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "商户端-营收统计")
@RestController
@RequestMapping("/api/v1/merchant/statistics")
@RequiredArgsConstructor
public class MerchantStatisticsController {

    private final TradeStatisticsService statisticsService;

    @GetMapping("/revenue")
    public Result<Map<String, Object>> revenue(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(statisticsService.merchantRevenue(UserContext.getUserId(), days));
    }

    @GetMapping("/products")
    public Result<List<ProductRankDTO>> products(@RequestParam(defaultValue = "30") int days) {
        return Result.ok(statisticsService.productRank(UserContext.getUserId(), days));
    }
}