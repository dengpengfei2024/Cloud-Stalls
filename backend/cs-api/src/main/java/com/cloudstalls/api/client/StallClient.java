package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.MarketStatsDTO;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 市集/摊位服务内部接口
 */
@FeignClient(name = "cs-market", path = "/internal", fallbackFactory = StallClientFallback.class)
public interface StallClient {

    @GetMapping("/stalls/{id}")
    Result<StallDTO> getStall(@PathVariable("id") Long id);

    @GetMapping("/stalls/owner/{userId}")
    Result<StallDTO> getStallByOwner(@PathVariable("userId") Long userId);

    @PostMapping("/stalls/{id}/credit")
    Result<Integer> adjustCredit(@PathVariable("id") Long id,
                                 @RequestParam("delta") int delta,
                                 @RequestParam("reason") String reason);

    @GetMapping("/stalls/{id}/open")
    Result<Boolean> isOpenToday(@PathVariable("id") Long id, @RequestParam("date") String date);

    @GetMapping("/stalls/top")
    Result<List<StallDTO>> topStalls(@RequestParam("marketId") Long marketId,
                                     @RequestParam(value = "limit", defaultValue = "10") int limit);

    @GetMapping("/markets/{id}/stats")
    Result<MarketStatsDTO> marketStats(@PathVariable("id") Long id, @RequestParam("date") String date);

    @GetMapping("/markets/{id}/uv-trend")
    Result<List<Map<String, Object>>> marketUvTrend(@PathVariable("id") Long id,
                                                    @RequestParam("days") int days);
}