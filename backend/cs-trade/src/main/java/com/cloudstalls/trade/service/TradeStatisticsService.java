package com.cloudstalls.trade.service;

import com.cloudstalls.api.dto.RevenuePointDTO;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.api.dto.TradeStatsDTO;
import com.cloudstalls.trade.dto.ProductRankDTO;
import com.cloudstalls.trade.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 交易统计：管理端看板 + 商户营收
 */
@Service
@RequiredArgsConstructor
public class TradeStatisticsService {

    private final OrderMapper orderMapper;
    private final SlotService slotService;

    public TradeStatsDTO stats(String date, Long marketId) {
        TradeStatsDTO dto = new TradeStatsDTO();
        dto.setDate(date);
        dto.setOrderCount(orderMapper.countByDate(date, marketId));
        dto.setPaidOrderCount(orderMapper.countPaidByDate(date, marketId));
        dto.setCanceledOrderCount(orderMapper.countCanceledByDate(date, marketId));
        BigDecimal amount = orderMapper.sumPaidAmount(date, marketId);
        dto.setPaidAmount(amount == null ? BigDecimal.ZERO : amount);
        return dto;
    }

    public List<RevenuePointDTO> trend(int days, Long marketId) {
        int span = Math.min(Math.max(days, 1), 30);
        LocalDateTime start = LocalDate.now().minusDays(span - 1L).atStartOfDay();
        return orderMapper.revenueTrend(start, marketId);
    }

    public Map<String, Object> merchantRevenue(Long userId, int days) {
        StallDTO stall = slotService.currentStall(userId);
        int span = Math.min(Math.max(days, 1), 30);
        LocalDateTime start = LocalDate.now().minusDays(span - 1L).atStartOfDay();
        List<RevenuePointDTO> trend = orderMapper.merchantRevenueTrend(stall.getId(), start);
        BigDecimal total = trend.stream().map(RevenuePointDTO::getAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long orders = trend.stream().mapToLong(RevenuePointDTO::getOrderCount).sum();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stallId", stall.getId());
        result.put("stallName", stall.getName());
        result.put("days", span);
        result.put("totalAmount", total);
        result.put("orderCount", orders);
        result.put("trend", trend);
        return result;
    }

    public List<ProductRankDTO> productRank(Long userId, int days) {
        StallDTO stall = slotService.currentStall(userId);
        int span = Math.min(Math.max(days, 1), 30);
        LocalDateTime start = LocalDate.now().minusDays(span - 1L).atStartOfDay();
        return orderMapper.productRank(stall.getId(), start);
    }
}