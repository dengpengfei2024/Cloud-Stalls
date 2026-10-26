package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.trade.entity.FundFlow;
import com.cloudstalls.trade.entity.RefundRecord;
import com.cloudstalls.trade.service.FundFlowService;
import com.cloudstalls.trade.service.RefundService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "管理端-退款审核与资金")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminFinanceController {

    private final RefundService refundService;
    private final FundFlowService fundFlowService;

    @Value("${seata.enabled:false}")
    private boolean seataEnabled;

    @Value("${seata.service.grouplist.default:127.0.0.1:8091}")
    private String seataServer;

    @GetMapping("/refunds")
    public Result<PageResult<RefundRecord>> refunds(PageQuery query,
                                                    @RequestParam(required = false) Integer status,
                                                    @RequestParam(required = false) Long stallId) {
        return Result.ok(refundService.adminPage(query, status, stallId));
    }

    @PostMapping("/refunds/{id}/approve")
    public Result<RefundRecord> approve(@PathVariable Long id,
                                        @RequestBody(required = false) Map<String, String> body) {
        return Result.ok(refundService.approveByAdmin(id,
                body == null ? null : body.get("remark")));
    }

    @PostMapping("/refunds/{id}/reject")
    public Result<RefundRecord> reject(@PathVariable Long id,
                                       @RequestBody(required = false) Map<String, String> body) {
        return Result.ok(refundService.rejectByAdmin(id,
                body == null ? null : body.get("remark")));
    }

    @GetMapping("/finance/summary")
    public Result<Map<String, Object>> summary() {
        return Result.ok(fundFlowService.summary(null, null));
    }

    @GetMapping("/finance/tx-status")
    public Result<Map<String, Object>> txStatus() {
        Map<String, Object> status = new java.util.LinkedHashMap<>();
        status.put("seataEnabled", seataEnabled);
        status.put("seataServer", seataServer);
        status.put("txServiceGroup", "cloud_stalls_tx_group");
        status.put("mode", "AT");
        return Result.ok(status);
    }

    @GetMapping("/finance/flows")
    public Result<PageResult<FundFlow>> flows(PageQuery query,
                                              @RequestParam(required = false) String orderNo,
                                              @RequestParam(required = false) Integer type,
                                              @RequestParam(required = false) Long stallId,
                                              @RequestParam(required = false) Long marketId) {
        return Result.ok(fundFlowService.page(query, orderNo, type, stallId, marketId));
    }
}