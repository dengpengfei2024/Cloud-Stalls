package com.cloudstalls.governance.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.api.client.StallClient;
import com.cloudstalls.api.event.CreditEvent;
import com.cloudstalls.api.util.FeignResults;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.governance.entity.CreditRecord;
import com.cloudstalls.governance.entity.CreditRule;
import com.cloudstalls.governance.mapper.CreditRecordMapper;
import com.cloudstalls.governance.mapper.CreditRuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * 信用分：事件驱动算分，规则可配置，流水可追溯
 * <p>分数上下限由摊位服务 DB 侧 LEAST/GREATEST 保证（0 ~ 120）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CreditService {

    private final CreditRuleMapper ruleMapper;
    private final CreditRecordMapper recordMapper;
    private final StallClient stallClient;
    private final StringRedisTemplate stringRedisTemplate;

    public List<CreditRule> rules() {
        return ruleMapper.selectList(Wrappers.<CreditRule>lambdaQuery().orderByAsc(CreditRule::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateRule(Long id, Integer scoreDelta, Integer enabled, String remark) {
        CreditRule rule = ruleMapper.selectById(id);
        if (rule == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "规则不存在");
        }
        if (scoreDelta != null) {
            rule.setScoreDelta(scoreDelta);
        }
        if (enabled != null) {
            rule.setEnabled(enabled);
        }
        if (StringUtils.hasText(remark)) {
            rule.setRemark(remark);
        }
        ruleMapper.updateById(rule);
    }

    public PageResult<CreditRecord> records(Long stallId, PageQuery query) {
        Page<CreditRecord> page = recordMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<CreditRecord>lambdaQuery()
                        .eq(stallId != null, CreditRecord::getStallId, stallId)
                        .orderByDesc(CreditRecord::getCreateTime));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 人工调分：必须留痕
     */
    @Transactional(rollbackFor = Exception.class)
    public int adjust(Long stallId, int delta, String remark) {
        String reason = StringUtils.hasText(remark) ? remark : "人工调整";
        int scoreAfter = FeignResults.require(stallClient.adjustCredit(stallId, delta, reason));
        CreditRecord record = new CreditRecord();
        record.setStallId(stallId);
        record.setRuleCode("MANUAL");
        record.setScoreDelta(delta);
        record.setScoreAfter(scoreAfter);
        record.setBizType("MANUAL");
        record.setBizId(UUID.randomUUID().toString().replace("-", ""));
        record.setRemark(reason);
        recordMapper.insert(record);
        return scoreAfter;
    }

    /**
     * 事件驱动算分：同一 bizId 只计算一次（Redis 幂等 + 流程可重试）
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyEvent(CreditEvent event) {
        if (event.getStallId() == null || !StringUtils.hasText(event.getRuleCode())) {
            return;
        }
        // MQ 消费者没有用户上下文，用事件里的租户回填，保证规则与流水落到正确租户
        if (event.getTenantId() != null) {
            TenantContext.set(event.getTenantId());
        }
        String bizId = StringUtils.hasText(event.getBizId())
                ? event.getBizId() : UUID.randomUUID().toString().replace("-", "");
        String idemKey = "credit:event:" + event.getStallId() + ":" + event.getRuleCode() + ":" + bizId;
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(idemKey, "1", Duration.ofDays(30));
        if (!Boolean.TRUE.equals(acquired)) {
            return;
        }
        try {
            CreditRule rule = ruleMapper.selectOne(Wrappers.<CreditRule>lambdaQuery()
                    .eq(CreditRule::getCode, event.getRuleCode())
                    .eq(CreditRule::getEnabled, 1)
                    .last("LIMIT 1"));
            if (rule == null) {
                log.warn("信用规则不存在或已停用 code={}", event.getRuleCode());
                return;
            }
            int scoreAfter = FeignResults.require(stallClient.adjustCredit(
                    event.getStallId(), rule.getScoreDelta(), rule.getName()));
            CreditRecord record = new CreditRecord();
            record.setStallId(event.getStallId());
            record.setRuleCode(rule.getCode());
            record.setScoreDelta(rule.getScoreDelta());
            record.setScoreAfter(scoreAfter);
            record.setBizType(event.getBizType());
            record.setBizId(bizId);
            record.setRemark(StringUtils.hasText(event.getRemark()) ? event.getRemark() : rule.getName());
            recordMapper.insert(record);
        } catch (Exception e) {
            // 失败释放幂等键，交给 MQ 重试
            stringRedisTemplate.delete(idemKey);
            throw e;
        }
    }
}