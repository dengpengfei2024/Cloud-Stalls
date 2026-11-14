package com.cloudstalls.ops.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.ops.entity.OpsAlert;
import com.cloudstalls.ops.entity.OpsSlowSql;
import com.cloudstalls.ops.mapper.OpsAlertMapper;
import com.cloudstalls.ops.mapper.OpsSlowSqlMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * 慢 SQL 诊断：规则匹配给出建议，不自动执行
 */
@Service
@RequiredArgsConstructor
public class SlowSqlService {

    private final OpsSlowSqlMapper slowSqlMapper;
    private final OpsAlertMapper alertMapper;

    public PageResult<OpsSlowSql> page(PageQuery query, BigDecimal minMs) {
        Page<OpsSlowSql> page = slowSqlMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<OpsSlowSql>lambdaQuery()
                        .ge(minMs != null, OpsSlowSql::getExecuteTime, minMs)
                        .orderByDesc(OpsSlowSql::getExecuteTime));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public OpsSlowSql analyze(Long id) {
        OpsSlowSql slowSql = slowSqlMapper.selectById(id);
        if (slowSql == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "慢 SQL 记录不存在");
        }
        StringBuilder result = new StringBuilder();
        StringBuilder suggestion = new StringBuilder();
        String sql = slowSql.getSqlText() == null ? "" : slowSql.getSqlText().toLowerCase(Locale.ROOT);

        long examined = slowSql.getRowsExamined() == null ? 0 : slowSql.getRowsExamined();
        long sent = slowSql.getRowsSent() == null ? 0 : slowSql.getRowsSent();
        if (sent > 0 && examined / Math.max(sent, 1) > 100) {
            result.append("扫描行数远大于返回行数；");
            suggestion.append("检查 WHERE 条件与联合索引顺序，避免回表放大。");
        }
        if (sql.contains("select *")) {
            result.append("使用 SELECT *；");
            suggestion.append("只查必要字段，减少网络与回表开销。");
        }
        if (sql.matches("(?s).*limit\\s+\\d{5,}.*")) {
            result.append("存在深分页；");
            suggestion.append("改用游标分页（WHERE id > lastId LIMIT n）。");
        }
        if (slowSql.getExecuteTime() != null
                && slowSql.getExecuteTime().compareTo(BigDecimal.valueOf(1000)) > 0) {
            result.append("执行超过 1s；");
            suggestion.append("补充索引或拆分大事务，避免长事务持有锁。");
        }
        if (result.isEmpty()) {
            result.append("未命中已知规则，建议结合执行计划进一步分析。");
            suggestion.append("使用 EXPLAIN 查看 type/key/rows，确认是否走索引。");
        }
        slowSql.setAnalyzeResult(result.toString());
        slowSql.setSuggestion(suggestion.toString());
        slowSqlMapper.updateById(slowSql);

        if (slowSql.getExecuteTime() != null
                && slowSql.getExecuteTime().compareTo(BigDecimal.valueOf(2000)) > 0) {
            OpsAlert alert = new OpsAlert();
            alert.setAlertType("SLOW_SQL");
            alert.setLevel(3);
            alert.setContent("慢 SQL 超过 2s：id=" + id + "，耗时 " + slowSql.getExecuteTime() + "ms");
            alert.setStatus(0);
            alertMapper.insert(alert);
        }
        return slowSql;
    }

    public void ackAlert(Long id) {
        OpsAlert alert = alertMapper.selectById(id);
        if (alert == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "告警不存在");
        }
        alert.setStatus(1);
        alert.setAckTime(LocalDateTime.now());
        alertMapper.updateById(alert);
    }

    public PageResult<OpsAlert> alerts(PageQuery query, Integer status) {
        Page<OpsAlert> page = alertMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<OpsAlert>lambdaQuery()
                        .eq(status != null, OpsAlert::getStatus, status)
                        .orderByDesc(OpsAlert::getCreateTime));
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}