package com.cloudstalls.ops.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.ops.entity.OpsAlert;
import com.cloudstalls.ops.entity.OpsSlowSql;
import com.cloudstalls.ops.mapper.OpsAlertMapper;
import com.cloudstalls.ops.mapper.OpsSlowSqlMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 巡检报告：慢 SQL TopN、告警、关键指标与建议
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final OpsSlowSqlMapper slowSqlMapper;
    private final OpsAlertMapper alertMapper;
    private final MetricCollectService metricCollectService;

    public Map<String, Object> generate() {
        List<OpsSlowSql> slowTop = slowSqlMapper.selectList(Wrappers.<OpsSlowSql>lambdaQuery()
                .orderByDesc(OpsSlowSql::getExecuteTime)
                .last("LIMIT 5"));
        long pendingAlerts = alertMapper.selectCount(Wrappers.<OpsAlert>lambdaQuery()
                .eq(OpsAlert::getStatus, 0));
        Map<String, BigDecimal> metrics = metricCollectService.latestSnapshot();

        List<String> actions = new ArrayList<>();
        if (pendingAlerts > 0) {
            actions.add("存在 " + pendingAlerts + " 条未处理告警，建议先认领再处置");
        }
        metrics.forEach((name, value) -> {
            if ("db.slow.queries".equals(name) && value != null
                    && value.compareTo(BigDecimal.valueOf(100)) > 0) {
                actions.add("慢查询累计超过 100，建议检查慢 SQL TopN 并补充索引");
            }
            if ("db.innodb.row.lock.waits".equals(name) && value != null
                    && value.compareTo(BigDecimal.valueOf(50)) > 0) {
                actions.add("行锁等待偏高，检查长事务与缺少索引的更新语句");
            }
        });
        if (actions.isEmpty()) {
            actions.add("本次巡检未发现异常，继续保持");
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("generatedAt", LocalDateTime.now());
        report.put("slowSqlTop", slowTop);
        report.put("pendingAlerts", pendingAlerts);
        report.put("metrics", metrics);
        report.put("actions", actions);
        report.put("disclaimer", "本报告只提供诊断与建议，处置需人工确认");
        return report;
    }
}