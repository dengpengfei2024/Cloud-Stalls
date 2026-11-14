package com.cloudstalls.governance.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.governance.dto.CreditAdjustRequest;
import com.cloudstalls.governance.dto.CreditRuleUpdateRequest;
import com.cloudstalls.governance.entity.CreditRecord;
import com.cloudstalls.governance.entity.CreditRule;
import com.cloudstalls.governance.service.CreditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理端-信用分")
@RestController
@RequestMapping("/api/v1/admin/credit")
@RequiredArgsConstructor
public class CreditAdminController {

    private final CreditService creditService;

    @GetMapping("/rules")
    public Result<List<CreditRule>> rules() {
        return Result.ok(creditService.rules());
    }

    @PutMapping("/rules/{id}")
    public Result<Void> updateRule(@PathVariable Long id,
                                   @RequestBody CreditRuleUpdateRequest request) {
        creditService.updateRule(id, request.getScoreDelta(), request.getEnabled(), request.getRemark());
        return Result.ok();
    }

    @GetMapping("/records")
    public Result<PageResult<CreditRecord>> records(PageQuery query,
                                                    @RequestParam(required = false) Long stallId) {
        return Result.ok(creditService.records(stallId, query));
    }

    @PostMapping("/adjust")
    public Result<Integer> adjust(@Valid @RequestBody CreditAdjustRequest request) {
        return Result.ok(creditService.adjust(request.getStallId(), request.getDelta(), request.getRemark()));
    }
}