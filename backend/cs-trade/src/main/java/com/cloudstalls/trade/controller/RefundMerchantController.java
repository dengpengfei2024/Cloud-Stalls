package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.trade.entity.FundFlow;
import com.cloudstalls.trade.entity.RefundRecord;
import com.cloudstalls.trade.service.FundFlowService;
import com.cloudstalls.trade.service.RefundService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "商户端-退款与资金")
@RestController
@RequestMapping("/api/v1/merchant")
@RequiredArgsConstructor
public class RefundMerchantController {

    private final RefundService refundService;
    private final FundFlowService fundFlowService;

    @GetMapping("/refunds")
    public Result<PageResult<RefundRecord>> page(PageQuery query,
                                                 @RequestParam(required = false) Integer status) {
        return Result.ok(refundService.merchantPage(UserContext.getUserId(), query, status));
    }

    @PostMapping("/refunds/{id}/approve")
    public Result<RefundRecord> approve(@PathVariable Long id,
                                        @RequestBody(required = false) Map<String, String> body) {
        return Result.ok(refundService.approveByMerchant(UserContext.getUserId(), id,
                body == null ? null : body.get("remark")));
    }

    @PostMapping("/refunds/{id}/reject")
    public Result<RefundRecord> reject(@PathVariable Long id,
                                       @RequestBody(required = false) Map<String, String> body) {
        return Result.ok(refundService.rejectByMerchant(UserContext.getUserId(), id,
                body == null ? null : body.get("remark")));
    }

    @GetMapping("/finance/summary")
    public Result<Map<String, Object>> summary() {
        Long stallId = refundService.stallIdOf(UserContext.getUserId());
        return Result.ok(fundFlowService.summary(stallId, null));
    }

    @GetMapping("/finance/flows")
    public Result<List<FundFlow>> flows(@RequestParam(defaultValue = "50") int limit) {
        return Result.ok(fundFlowService.stallFlows(refundService.stallIdOf(UserContext.getUserId()), limit));
    }
}