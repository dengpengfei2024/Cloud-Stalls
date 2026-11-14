package com.cloudstalls.ops.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.ops.dto.KnowledgeQueryRequest;
import com.cloudstalls.ops.entity.OpsAlert;
import com.cloudstalls.ops.entity.OpsKnowledge;
import com.cloudstalls.ops.entity.OpsMetric;
import com.cloudstalls.ops.entity.OpsSlowSql;
import com.cloudstalls.ops.service.KnowledgeService;
import com.cloudstalls.ops.service.MetricCollectService;
import com.cloudstalls.ops.service.ReportService;
import com.cloudstalls.ops.service.SlowSqlService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * AIDBA 运维控制台
 */
@Tag(name = "管理端-AIDBA 可观测")
@RestController
@RequestMapping("/api/v1/admin/ops")
@RequiredArgsConstructor
public class OpsController {

    private final MetricCollectService metricCollectService;
    private final SlowSqlService slowSqlService;
    private final KnowledgeService knowledgeService;
    private final ReportService reportService;

    @GetMapping("/metrics")
    public Result<List<OpsMetric>> metrics(@RequestParam(required = false) String name,
                                           @RequestParam(defaultValue = "60") int minutes) {
        return Result.ok(metricCollectService.query(name, minutes));
    }

    @GetMapping("/slow-sql")
    public Result<PageResult<OpsSlowSql>> slowSql(PageQuery query,
                                                  @RequestParam(required = false) BigDecimal minMs) {
        return Result.ok(slowSqlService.page(query, minMs));
    }

    @PostMapping("/slow-sql/{id}/analyze")
    public Result<OpsSlowSql> analyze(@PathVariable Long id) {
        return Result.ok(slowSqlService.analyze(id));
    }

    @GetMapping("/alerts")
    public Result<PageResult<OpsAlert>> alerts(PageQuery query,
                                               @RequestParam(required = false) Integer status) {
        return Result.ok(slowSqlService.alerts(query, status));
    }

    @PostMapping("/alerts/{id}/ack")
    public Result<Void> ack(@PathVariable Long id) {
        slowSqlService.ackAlert(id);
        return Result.ok();
    }

    @GetMapping("/reports")
    public Result<Map<String, Object>> report() {
        return Result.ok(reportService.generate());
    }

    @GetMapping("/knowledge")
    public Result<List<OpsKnowledge>> knowledge() {
        return Result.ok(knowledgeService.list());
    }

    @PostMapping("/knowledge/query")
    public Result<List<Map<String, Object>>> query(@Valid @RequestBody KnowledgeQueryRequest request) {
        return Result.ok(knowledgeService.query(request.getQuestion()));
    }
}