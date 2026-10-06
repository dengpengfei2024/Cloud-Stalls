package com.cloudstalls.market.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.api.client.UserClient;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.ApplyRequest;
import com.cloudstalls.market.dto.AuditRemarkRequest;
import com.cloudstalls.market.dto.StallSaveRequest;
import com.cloudstalls.market.entity.Stall;
import com.cloudstalls.market.entity.StallAudit;
import com.cloudstalls.market.mapper.StallAuditMapper;
import com.cloudstalls.market.mapper.StallMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 入驻审核：摊主提交 -> 管理端审核 -> 通过自动建摊并绑定摊主
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final StallAuditMapper auditMapper;
    private final StallMapper stallMapper;
    private final StallService stallService;
    private final MarketService marketService;
    private final UserClient userClient;

    @Transactional(rollbackFor = Exception.class)
    public Long apply(Long userId, ApplyRequest request) {
        marketService.requireMarket(request.getMarketId());
        if (stallMapper.selectCount(Wrappers.<Stall>lambdaQuery()
                .eq(Stall::getOwnerUserId, userId)) > 0) {
            throw new BizException(ErrorCode.REPEAT_SUBMIT, "您已有摊位，无需重复申请");
        }
        Long pending = auditMapper.selectCount(Wrappers.<StallAudit>lambdaQuery()
                .eq(StallAudit::getApplyUserId, userId)
                .eq(StallAudit::getStatus, 0));
        if (pending != null && pending > 0) {
            throw new BizException(ErrorCode.REPEAT_SUBMIT, "已有待审核的申请，请耐心等待");
        }
        StallAudit audit = new StallAudit();
        audit.setMarketId(request.getMarketId());
        audit.setApplyUserId(userId);
        audit.setStallName(request.getStallName());
        audit.setCategory(request.getCategory());
        audit.setContactPhone(request.getContactPhone());
        audit.setMaterial(request.getMaterial());
        audit.setStatus(0);
        auditMapper.insert(audit);
        return audit.getId();
    }

    public StallAudit status(Long userId) {
        return auditMapper.selectOne(Wrappers.<StallAudit>lambdaQuery()
                .eq(StallAudit::getApplyUserId, userId)
                .orderByDesc(StallAudit::getId)
                .last("LIMIT 1"));
    }

    public StallAudit get(Long id) {
        StallAudit audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "审核单不存在");
        }
        return audit;
    }

    public PageResult<StallAudit> page(PageQuery query, Integer status) {
        Page<StallAudit> page = auditMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<StallAudit>lambdaQuery()
                        .eq(status != null, StallAudit::getStatus, status)
                        .orderByAsc(StallAudit::getStatus)
                        .orderByDesc(StallAudit::getCreateTime));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long approve(Long id, AuditRemarkRequest request) {
        StallAudit audit = requirePending(id);
        StallSaveRequest stallRequest = new StallSaveRequest();
        stallRequest.setMarketId(audit.getMarketId());
        stallRequest.setOwnerUserId(audit.getApplyUserId());
        stallRequest.setName(audit.getStallName());
        stallRequest.setCategory(audit.getCategory());
        stallRequest.setCode(StringUtils.hasText(request.getCode()) ? request.getCode() : null);
        stallRequest.setStatus(1);
        stallRequest.setSubscriptionType(1);
        Long stallId = stallService.create(stallRequest);
        // 消费者申请入驻的，通过后升级为摊主；失败不影响审核结果
        try {
            userClient.upgradeOwner(audit.getApplyUserId());
        } catch (Exception e) {
            log.warn("升级摊主账号失败 userId={}", audit.getApplyUserId(), e);
        }

        audit.setStatus(1);
        audit.setRemark(request.getRemark());
        audit.setAuditTime(LocalDateTime.now());
        auditMapper.updateById(audit);
        return stallId;
    }

    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, AuditRemarkRequest request) {
        if (!StringUtils.hasText(request.getRemark())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "驳回必须填写原因");
        }
        StallAudit audit = requirePending(id);
        audit.setStatus(2);
        audit.setRemark(request.getRemark());
        audit.setAuditTime(LocalDateTime.now());
        auditMapper.updateById(audit);
    }

    private StallAudit requirePending(Long id) {
        StallAudit audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "审核单不存在");
        }
        if (audit.getStatus() != 0) {
            throw new BizException(ErrorCode.ORDER_STATUS_INVALID, "该申请已处理");
        }
        return audit;
    }
}