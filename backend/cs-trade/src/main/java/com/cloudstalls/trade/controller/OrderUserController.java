package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.trade.dto.OrderActionRequest;
import com.cloudstalls.trade.dto.OrderCreateRequest;
import com.cloudstalls.trade.dto.OrderVO;
import com.cloudstalls.trade.dto.PayVO;
import com.cloudstalls.trade.entity.RefundRecord;
import com.cloudstalls.trade.service.OrderService;
import com.cloudstalls.trade.service.PaymentService;
import com.cloudstalls.trade.service.RefundService;
import com.cloudstalls.trade.sse.SseEmitterManager;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "用户端-订单")
@RestController
@RequestMapping("/api/v1/user/orders")
@RequiredArgsConstructor
public class OrderUserController {

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final RefundService refundService;
    private final SseEmitterManager sseEmitterManager;

    @Operation(summary = "下单（必须携带 Idempotency-Key）")
    @PostMapping
    public Result<OrderVO> create(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                  @Valid @RequestBody OrderCreateRequest request) {
        return Result.ok(orderService.create(UserContext.getUserId(), idempotencyKey, request));
    }

    @GetMapping
    public Result<PageResult<OrderVO>> page(PageQuery query,
                                            @RequestParam(required = false) Integer status) {
        return Result.ok(orderService.userPage(UserContext.getUserId(), status, query));
    }

    @GetMapping("/{orderNo}")
    public Result<OrderVO> detail(@PathVariable String orderNo) {
        return Result.ok(orderService.detail(orderNo, UserContext.getUserId()));
    }

    @PostMapping("/{orderNo}/pay")
    public Result<PayVO> pay(@PathVariable String orderNo) {
        return Result.ok(paymentService.pay(UserContext.getUserId(), orderNo));
    }

    @PostMapping("/{orderNo}/cancel")
    public Result<Void> cancel(@PathVariable String orderNo,
                               @RequestBody(required = false) OrderActionRequest request) {
        orderService.cancel(UserContext.getUserId(), orderNo,
                request == null ? null : request.getReason());
        return Result.ok();
    }

    @Operation(summary = "申请退款（已支付且未完成的订单）")
    @PostMapping("/{orderNo}/refund")
    public Result<RefundRecord> refund(@PathVariable String orderNo,
                                       @RequestBody(required = false) OrderActionRequest request) {
        return Result.ok(refundService.apply(UserContext.getUserId(), orderNo,
                request == null ? null : request.getReason()));
    }

    @Operation(summary = "SSE 订阅订单状态与叫号")
    @GetMapping(value = "/{orderNo}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable String orderNo) {
        // 先校验归属，再建立长连接
        orderService.detail(orderNo, UserContext.getUserId());
        return sseEmitterManager.subscribe(orderNo);
    }
}