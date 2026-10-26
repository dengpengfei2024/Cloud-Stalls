package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.trade.dto.OrderActionRequest;
import com.cloudstalls.trade.dto.OrderVO;
import com.cloudstalls.trade.service.OrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "商户端-订单")
@RestController
@RequestMapping("/api/v1/merchant/orders")
@RequiredArgsConstructor
public class OrderMerchantController {

    private final OrderService orderService;

    @GetMapping
    public Result<PageResult<OrderVO>> page(PageQuery query,
                                            @RequestParam(required = false) Integer status) {
        return Result.ok(orderService.merchantPage(UserContext.getUserId(), status, query));
    }

    @GetMapping("/{orderNo}")
    public Result<OrderVO> detail(@PathVariable String orderNo) {
        return Result.ok(orderService.detailForMerchant(orderNo, UserContext.getUserId()));
    }

    @PostMapping("/{orderNo}/accept")
    public Result<Void> accept(@PathVariable String orderNo) {
        orderService.accept(UserContext.getUserId(), orderNo);
        return Result.ok();
    }

    @PostMapping("/{orderNo}/start")
    public Result<Void> start(@PathVariable String orderNo) {
        orderService.startMaking(UserContext.getUserId(), orderNo);
        return Result.ok();
    }

    @PostMapping("/{orderNo}/ready")
    public Result<Void> ready(@PathVariable String orderNo) {
        orderService.ready(UserContext.getUserId(), orderNo);
        return Result.ok();
    }

    @PostMapping("/{orderNo}/complete")
    public Result<Void> complete(@PathVariable String orderNo) {
        orderService.complete(UserContext.getUserId(), orderNo);
        return Result.ok();
    }

    @PostMapping("/{orderNo}/reject")
    public Result<Void> reject(@PathVariable String orderNo,
                               @RequestBody(required = false) OrderActionRequest request) {
        orderService.reject(UserContext.getUserId(), orderNo,
                request == null ? null : request.getReason());
        return Result.ok();
    }
}