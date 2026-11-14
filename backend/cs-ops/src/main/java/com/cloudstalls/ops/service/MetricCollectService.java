package com.cloudstalls.ops.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudstalls.ops.entity.OpsMetric;
import com.cloudstalls.ops.mapper.OpsMetricMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 指标采集：JVM + MySQL 全局状态，每分钟一次
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricCollectService {

    private final OpsMetricMapper metricMapper;
    private final JdbcTemplate jdbcTemplate;

    @Scheduled(fixedDelay = 60_000, initialDelay = 20_000)
    public void collect() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        record("jvm.heap.used.mb", heap.getUsed() / 1024.0 / 1024.0, null);
        record("jvm.threads.live", ManagementFactory.getThreadMXBean().getThreadCount(), null);
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList("SHOW GLOBAL STATUS");
            Map<String, String> status = rows.stream().collect(Collectors.toMap(
                    row -> String.valueOf(row.get("Variable_name")),
                    row -> String.valueOf(row.get("Value")),
                    (a, b) -> a));
            record("db.threads.connected", parse(status.get("Threads_connected")), "mysql");
            record("db.slow.queries", parse(status.get("Slow_queries")), "mysql");
            record("db.innodb.row.lock.waits", parse(status.get("Innodb_row_lock_waits")), "mysql");
            record("db.questions", parse(status.get("Questions")), "mysql");
        } catch (Exception e) {
            log.warn("采集 MySQL 指标失败: {}", e.getMessage());
        }
    }

    public List<OpsMetric> query(String name, int minutes) {
        int span = Math.min(Math.max(minutes, 1), 1440);
        return metricMapper.selectList(Wrappers.<OpsMetric>lambdaQuery()
                .eq(name != null && !name.isBlank(), OpsMetric::getMetricName, name)
                .ge(OpsMetric::getCollectTime, LocalDateTime.now().minusMinutes(span))
                .orderByDesc(OpsMetric::getCollectTime)
                .last("LIMIT 500"));
    }

    public Map<String, BigDecimal> latestSnapshot() {
        return metricMapper.selectList(Wrappers.<OpsMetric>lambdaQuery()
                        .orderByDesc(OpsMetric::getCollectTime)
                        .last("LIMIT 200"))
                .stream()
                .collect(Collectors.toMap(OpsMetric::getMetricName,
                        OpsMetric::getMetricValue, (a, b) -> a));
    }

    private void record(String name, double value, String tags) {
        OpsMetric metric = new OpsMetric();
        metric.setMetricName(name);
        metric.setMetricValue(BigDecimal.valueOf(value));
        metric.setTags(tags);
        metricMapper.insert(metric);
    }

    private double parse(String value) {
        if (value == null) {
            return 0;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}