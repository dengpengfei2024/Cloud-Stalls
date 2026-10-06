package com.cloudstalls.market.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.market.dto.ApplyRequest;
import com.cloudstalls.market.entity.StallAudit;
import com.cloudstalls.market.service.AuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "商户端-入驻")
@RestController
@RequestMapping("/api/v1/merchant")
@RequiredArgsConstructor
public class MerchantApplyController {

    private final AuditService auditService;

    @PostMapping("/apply")
    public Result<Long> apply(@Valid @RequestBody ApplyRequest request) {
        return Result.ok(auditService.apply(UserContext.getUserId(), request));
    }

    @GetMapping("/apply/status")
    public Result<StallAudit> status() {
        return Result.ok(auditService.status(UserContext.getUserId()));
    }
}