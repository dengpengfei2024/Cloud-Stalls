package com.cloudstalls.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.PackageRequest;
import com.cloudstalls.market.dto.SubscriptionVO;
import com.cloudstalls.market.entity.Stall;
import com.cloudstalls.market.entity.StallSubscription;
import com.cloudstalls.market.mapper.StallSubscriptionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 套餐：展示版（可上架不可接单）/ 经营版（可接单收款）
 * <p>本期只做功能开关，不做配额与阶梯计费。</p>
 */
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private static final BigDecimal BUSINESS_MONTHLY_PRICE = new BigDecimal("299.00");

    private final StallSubscriptionMapper subscriptionMapper;
    private final StallService stallService;

    public SubscriptionVO info(Long userId) {
        return buildInfo(stallService.requireByOwner(userId));
    }

    public SubscriptionVO infoByStall(Long stallId) {
        return buildInfo(stallService.require(stallId));
    }

    private SubscriptionVO buildInfo(Stall stall) {
        SubscriptionVO vo = new SubscriptionVO();
        vo.setStallId(stall.getId());
        vo.setStallName(stall.getName());
        vo.setSubscriptionType(stall.getSubscriptionType());
        vo.setSubscriptionExpire(stall.getSubscriptionExpire());
        vo.setActive(stall.getSubscriptionExpire() != null
                && stall.getSubscriptionExpire().isAfter(LocalDateTime.now()));
        List<StallSubscription> records = subscriptionMapper.selectList(
                Wrappers.<StallSubscription>lambdaQuery()
                        .eq(StallSubscription::getStallId, stall.getId())
                        .orderByDesc(StallSubscription::getId)
                        .last("LIMIT 12"));
        vo.setRecords(records);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public SubscriptionVO purchase(Long userId, PackageRequest request) {
        Stall stall = stallService.requireByOwner(userId);
        return purchaseForStall(stall.getId(), request);
    }

    /**
     * 管理端为指定摊位开通/续费
     */
    @Transactional(rollbackFor = Exception.class)
    public SubscriptionVO purchaseForStall(Long stallId, PackageRequest request) {
        Stall stall = stallService.require(stallId);
        int type = request.getSubscriptionType() == null ? 2 : request.getSubscriptionType();
        if (type != 1 && type != 2) {
            throw new BizException(ErrorCode.PARAM_ERROR, "套餐类型不合法");
        }
        int months = request.getMonths() == null ? 1 : Math.max(1, request.getMonths());

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = stall.getSubscriptionExpire() != null
                && stall.getSubscriptionExpire().isAfter(now)
                ? stall.getSubscriptionExpire() : now;
        LocalDateTime end = start.plusMonths(months);
        BigDecimal amount = type == 2 ? BUSINESS_MONTHLY_PRICE.multiply(BigDecimal.valueOf(months))
                : BigDecimal.ZERO;

        StallSubscription subscription = new StallSubscription();
        subscription.setStallId(stall.getId());
        subscription.setPackageType(type);
        subscription.setStartTime(start);
        subscription.setEndTime(end);
        subscription.setAmount(amount);
        subscription.setStatus(1);
        subscriptionMapper.insert(subscription);

        stall.setSubscriptionType(type);
        stall.setSubscriptionExpire(end);
        stallService.updateSubscription(stall);
        return buildInfo(stall);
    }
}