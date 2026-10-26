package com.cloudstalls.trade.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.trade.entity.FundFlow;
import com.cloudstalls.trade.entity.Order;
import com.cloudstalls.trade.entity.RefundRecord;
import com.cloudstalls.trade.mapper.FundFlowMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 资金流水：支付/退款都写一条，前端资金看板直接按流水聚合。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FundFlowService {

    public static final int TYPE_PAY = 1;
    public static final int TYPE_REFUND = 2;
    public static final int DIRECTION_IN = 1;
    public static final int DIRECTION_OUT = 2;

    private final FundFlowMapper fundFlowMapper;

    @Transactional(rollbackFor = Exception.class)
    public void recordPay(Order order, String tradeNo) {
        FundFlow flow = base(order);
        flow.setFlowNo(nextNo("FFP"));
        flow.setType(TYPE_PAY);
        flow.setDirection(DIRECTION_IN);
        flow.setAmount(order.getPayAmount());
        flow.setChannel(order.getPayChannel());
        flow.setStatus(1);
        flow.setBizNo(tradeNo);
        flow.setRemark("订单支付入账");
        fundFlowMapper.insert(flow);
    }

    @Transactional(rollbackFor = Exception.class)
    public void recordRefund(Order order, RefundRecord refund) {
        FundFlow flow = base(order);
        flow.setFlowNo(nextNo("FFR"));
        flow.setType(TYPE_REFUND);
        flow.setDirection(DIRECTION_OUT);
        flow.setAmount(refund.getAmount() == null ? order.getPayAmount() : refund.getAmount());
        flow.setChannel(refund.getChannel() == null ? "MOCK" : refund.getChannel());
        flow.setStatus(1);
        flow.setBizNo(refund.getRefundNo());
        flow.setRemark("订单退款出账");
        fundFlowMapper.insert(flow);
    }

    public PageResult<FundFlow> page(PageQuery query, String orderNo, Integer type,
                                     Long stallId, Long marketId) {
        Page<FundFlow> page = fundFlowMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<FundFlow>lambdaQuery()
                        .eq(orderNo != null && !orderNo.isBlank(), FundFlow::getOrderNo, orderNo)
                        .eq(type != null, FundFlow::getType, type)
                        .eq(stallId != null, FundFlow::getStallId, stallId)
                        .eq(marketId != null, FundFlow::getMarketId, marketId)
                        .orderByDesc(FundFlow::getId));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public List<FundFlow> userFlows(Long userId, int limit) {
        return fundFlowMapper.selectList(Wrappers.<FundFlow>lambdaQuery()
                .eq(FundFlow::getUserId, userId)
                .orderByDesc(FundFlow::getId)
                .last("LIMIT " + Math.min(Math.max(limit, 1), 100)));
    }

    public List<FundFlow> stallFlows(Long stallId, int limit) {
        return fundFlowMapper.selectList(Wrappers.<FundFlow>lambdaQuery()
                .eq(FundFlow::getStallId, stallId)
                .orderByDesc(FundFlow::getId)
                .last("LIMIT " + Math.min(Math.max(limit, 1), 100)));
    }

    public Map<String, Object> summary(Long stallId, Long marketId) {
        List<FundFlow> flows = fundFlowMapper.selectList(Wrappers.<FundFlow>lambdaQuery()
                .eq(stallId != null, FundFlow::getStallId, stallId)
                .eq(marketId != null, FundFlow::getMarketId, marketId)
                .eq(FundFlow::getStatus, 1));
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal refund = BigDecimal.ZERO;
        for (FundFlow flow : flows) {
            if (flow.getType() != null && flow.getType() == TYPE_PAY) {
                income = income.add(flow.getAmount());
            } else if (flow.getType() != null && flow.getType() == TYPE_REFUND) {
                refund = refund.add(flow.getAmount());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("income", income);
        result.put("refund", refund);
        result.put("net", income.subtract(refund));
        result.put("flowCount", flows.size());
        result.put("generatedAt", LocalDateTime.now());
        return result;
    }

    private FundFlow base(Order order) {
        FundFlow flow = new FundFlow();
        flow.setTenantId(order.getTenantId() == null ? TenantContext.getTenantId() : order.getTenantId());
        flow.setOrderNo(order.getOrderNo());
        flow.setUserId(order.getUserId());
        flow.setStallId(order.getStallId());
        flow.setMarketId(order.getMarketId());
        return flow;
    }

    private String nextNo(String prefix) {
        return prefix + System.currentTimeMillis()
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }
}