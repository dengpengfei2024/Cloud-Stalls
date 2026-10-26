package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.trade.dto.PayCallbackRequest;
import com.cloudstalls.trade.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开放接口：支付回调（验签 + 幂等 + 金额二次校验）
 */
@Tag(name = "开放接口-支付回调")
@RestController
@RequestMapping("/api/v1/open/pay")
@RequiredArgsConstructor
public class OpenPayController {

    private final PaymentService paymentService;

    @Operation(summary = "支付结果回调")
    @PostMapping("/callback/{channel}")
    public Result<Void> callback(@PathVariable String channel,
                                 @Valid @RequestBody PayCallbackRequest request) {
        paymentService.callback(channel, request);
        return Result.ok();
    }

    @Operation(summary = "沙箱：模拟支付成功（生产环境必须关闭）")
    @PostMapping("/mock-success/{orderNo}")
    public Result<Void> mockSuccess(@PathVariable String orderNo) {
        paymentService.callback("MOCK", paymentService.mockRequest(orderNo));
        return Result.ok();
    }
}