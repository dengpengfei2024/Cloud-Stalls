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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "用户端-退款与资金流水")
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class RefundUserController {

    private final RefundService refundService;
    private final FundFlowService fundFlowService;

    @GetMapping("/refunds")
    public Result<PageResult<RefundRecord>> page(PageQuery query,
                                                 @RequestParam(required = false) Integer status) {
        return Result.ok(refundService.userPage(UserContext.getUserId(), query, status));
    }

    @PostMapping("/refunds/{id}/cancel")
    public Result<RefundRecord> cancel(@PathVariable Long id) {
        return Result.ok(refundService.cancel(UserContext.getUserId(), id));
    }

    @GetMapping("/finance/flows")
    public Result<List<FundFlow>> flows(@RequestParam(defaultValue = "20") int limit) {
        return Result.ok(fundFlowService.userFlows(UserContext.getUserId(), limit));
    }
}