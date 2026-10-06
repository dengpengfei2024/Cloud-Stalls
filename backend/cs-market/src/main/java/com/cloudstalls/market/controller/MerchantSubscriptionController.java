package com.cloudstalls.market.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.market.dto.PackageRequest;
import com.cloudstalls.market.dto.SubscriptionVO;
import com.cloudstalls.market.service.SubscriptionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "商户端-套餐")
@RestController
@RequestMapping("/api/v1/merchant")
@RequiredArgsConstructor
public class MerchantSubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/subscription")
    public Result<SubscriptionVO> info() {
        return Result.ok(subscriptionService.info(UserContext.getUserId()));
    }

    @PostMapping("/subscription/purchase")
    public Result<SubscriptionVO> purchase(@Valid @RequestBody PackageRequest request) {
        return Result.ok(subscriptionService.purchase(UserContext.getUserId(), request));
    }
}