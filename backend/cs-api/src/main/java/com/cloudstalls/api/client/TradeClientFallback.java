package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.RevenuePointDTO;
import com.cloudstalls.api.dto.TradeStatsDTO;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 看板查询降级：交易服务不可用时返回空统计，页面仍可展示其他维度
 */
@Component
public class TradeClientFallback implements FallbackFactory<TradeClient> {

    @Override
    public TradeClient create(Throwable cause) {
        return new TradeClient() {
            @Override
            public Result<TradeStatsDTO> stats(String date, Long marketId) {
                return Result.ok(TradeStatsDTO.empty(date));
            }

            @Override
            public Result<List<RevenuePointDTO>> revenueTrend(int days, Long marketId) {
                return Result.ok(List.of());
            }
        };
    }
}