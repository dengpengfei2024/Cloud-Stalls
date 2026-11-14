package com.cloudstalls.governance.service;

import com.cloudstalls.api.client.MarketingClient;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.client.TradeClient;
import com.cloudstalls.api.dto.MarketStatsDTO;
import com.cloudstalls.api.dto.RankItemDTO;
import com.cloudstalls.api.dto.RevenuePointDTO;
import com.cloudstalls.api.dto.TradeStatsDTO;
import com.cloudstalls.api.util.FeignResults;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 经营看板聚合：交易 + 出摊 + 客流 + 热榜
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TradeClient tradeClient;
    private final StallClient stallClient;
    private final MarketingClient marketingClient;

    public Map<String, Object> overview(Long marketId, String date) {
        String day = date == null ? LocalDate.now().toString() : date;
        TradeStatsDTO trade = FeignResults.require(tradeClient.stats(day, marketId));
        List<RankItemDTO> hot = FeignResults.require(marketingClient.hotRank(day, 5));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", day);
        result.put("revenue", trade.getPaidAmount());
        result.put("orderCount", trade.getOrderCount());
        result.put("paidOrderCount", trade.getPaidOrderCount());
        result.put("canceledOrderCount", trade.getCanceledOrderCount());
        if (marketId != null) {
            MarketStatsDTO market = FeignResults.require(stallClient.marketStats(marketId, day));
            result.put("marketId", marketId);
            result.put("stallCount", market.getStallCount());
            result.put("openStallCount", market.getOpenStallCount());
            result.put("attendanceRate", market.getAttendanceRate());
            result.put("uv", market.getUv());
        }
        result.put("hotStalls", hot);
        result.put("generatedAt", LocalDateTime.now());
        return result;
    }

    public List<Map<String, Object>> traffic(Long marketId, int days) {
        int span = Math.min(Math.max(days, 1), 30);
        List<RevenuePointDTO> revenue = FeignResults.require(tradeClient.revenueTrend(span, marketId));
        List<Map<String, Object>> uvTrend = marketId == null
                ? List.of() : FeignResults.require(stallClient.marketUvTrend(marketId, span));

        Map<String, Map<String, Object>> byDate = new TreeMap<>();
        for (RevenuePointDTO point : revenue) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", point.getDate());
            item.put("amount", point.getAmount());
            item.put("orderCount", point.getOrderCount());
            item.put("uv", 0);
            byDate.put(point.getDate(), item);
        }
        for (Map<String, Object> point : uvTrend) {
            String date = String.valueOf(point.get("date"));
            Map<String, Object> item = byDate.computeIfAbsent(date, key -> {
                Map<String, Object> created = new LinkedHashMap<>();
                created.put("date", key);
                created.put("amount", 0);
                created.put("orderCount", 0);
                return created;
            });
            item.put("uv", point.get("uv"));
        }
        return new ArrayList<>(byDate.values());
    }

    public List<RankItemDTO> stallRank(String date, int limit) {
        return FeignResults.require(marketingClient.hotRank(date, limit));
    }
}