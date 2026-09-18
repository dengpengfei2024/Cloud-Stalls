package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.MarketStatsDTO;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class StallClientFallback implements FallbackFactory<StallClient> {

    @Override
    public StallClient create(Throwable cause) {
        return new StallClient() {
            @Override
            public Result<StallDTO> getStall(Long id) {
                return Result.fail(ErrorCode.THIRD_PARTY_TIMEOUT.getCode(), "摊位服务不可用");
            }

            @Override
            public Result<StallDTO> getStallByOwner(Long userId) {
                return Result.fail(ErrorCode.THIRD_PARTY_TIMEOUT.getCode(), "摊位服务不可用");
            }

            @Override
            public Result<Integer> adjustCredit(Long id, int delta, String reason) {
                return Result.fail(ErrorCode.THIRD_PARTY_TIMEOUT.getCode(), "摊位服务不可用");
            }

            @Override
            public Result<Boolean> isOpenToday(Long id, String date) {
                return Result.ok(Boolean.FALSE);
            }

            @Override
            public Result<List<StallDTO>> topStalls(Long marketId, int limit) {
                return Result.ok(List.of());
            }

            @Override
            public Result<MarketStatsDTO> marketStats(Long id, String date) {
                MarketStatsDTO dto = new MarketStatsDTO();
                dto.setMarketId(id);
                dto.setDate(date);
                return Result.ok(dto);
            }

            @Override
            public Result<List<Map<String, Object>>> marketUvTrend(Long id, int days) {
                return Result.ok(List.of());
            }
        };
    }
}