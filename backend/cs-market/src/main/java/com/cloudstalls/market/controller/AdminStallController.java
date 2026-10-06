package com.cloudstalls.market.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.market.dto.AuditRemarkRequest;
import com.cloudstalls.market.dto.CertificateRequest;
import com.cloudstalls.market.dto.PackageRequest;
import com.cloudstalls.market.dto.StallSaveRequest;
import com.cloudstalls.market.dto.StallStatusRequest;
import com.cloudstalls.market.dto.StallVO;
import com.cloudstalls.market.dto.SubscriptionVO;
import com.cloudstalls.market.entity.StallAudit;
import com.cloudstalls.market.entity.StallCertificate;
import com.cloudstalls.market.service.AuditService;
import com.cloudstalls.market.service.CertificateService;
import com.cloudstalls.market.service.StallService;
import com.cloudstalls.market.service.SubscriptionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理端-摊位/审核/证照/套餐")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminStallController {

    private final StallService stallService;
    private final AuditService auditService;
    private final CertificateService certificateService;
    private final SubscriptionService subscriptionService;

    @GetMapping("/stalls")
    public Result<PageResult<StallVO>> page(PageQuery query,
                                            @RequestParam(required = false) Long marketId,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String category,
                                            @RequestParam(required = false) String keyword) {
        return Result.ok(stallService.adminPage(query, marketId, status, category, keyword));
    }

    @PostMapping("/stalls")
    public Result<Long> create(@Valid @RequestBody StallSaveRequest request) {
        return Result.ok(stallService.create(request));
    }

    @GetMapping("/stalls/{id}")
    public Result<StallVO> detail(@PathVariable Long id) {
        StallVO vo = stallService.detail(id);
        if (vo == null) {
            throw new com.cloudstalls.common.exception.BizException(
                    com.cloudstalls.common.api.ErrorCode.NOT_FOUND, "摊位不存在");
        }
        return Result.ok(vo);
    }

    @PutMapping("/stalls/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody StallSaveRequest request) {
        stallService.update(id, request);
        return Result.ok();
    }

    @PatchMapping("/stalls/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody StallStatusRequest request) {
        stallService.changeStatus(id, request.getStatus());
        return Result.ok();
    }

    /* ---------- 入驻审核 ---------- */

    @GetMapping("/stalls/audits")
    public Result<PageResult<StallAudit>> audits(PageQuery query,
                                                 @RequestParam(required = false) Integer status) {
        return Result.ok(auditService.page(query, status));
    }

    @GetMapping("/stalls/audits/{id}")
    public Result<StallAudit> auditDetail(@PathVariable Long id) {
        return Result.ok(auditService.get(id));
    }

    @PostMapping("/stalls/audits/{id}/approve")
    public Result<Long> approve(@PathVariable Long id, @RequestBody(required = false) AuditRemarkRequest request) {
        return Result.ok(auditService.approve(id, request == null ? new AuditRemarkRequest() : request));
    }

    @PostMapping("/stalls/audits/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestBody AuditRemarkRequest request) {
        auditService.reject(id, request);
        return Result.ok();
    }

    /* ---------- 证照 ---------- */

    @GetMapping("/stalls/{id}/certificates")
    public Result<List<StallCertificate>> certificates(@PathVariable Long id) {
        return Result.ok(certificateService.listByStall(id));
    }

    @PostMapping("/stalls/{id}/certificates")
    public Result<Long> saveCertificate(@PathVariable Long id, @Valid @RequestBody CertificateRequest request) {
        return Result.ok(certificateService.save(id, request));
    }

    @PutMapping("/certificates/{id}")
    public Result<Void> updateCertificate(@PathVariable Long id, @Valid @RequestBody CertificateRequest request) {
        certificateService.update(id, request);
        return Result.ok();
    }

    /* ---------- 套餐 ---------- */

    @PutMapping("/stalls/{id}/package")
    public Result<SubscriptionVO> openPackage(@PathVariable Long id, @Valid @RequestBody PackageRequest request) {
        return Result.ok(subscriptionService.purchaseForStall(id, request));
    }
}