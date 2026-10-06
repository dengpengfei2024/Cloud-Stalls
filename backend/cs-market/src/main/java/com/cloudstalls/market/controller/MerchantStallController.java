package com.cloudstalls.market.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.market.dto.CertificateRequest;
import com.cloudstalls.market.dto.MerchantStallUpdateRequest;
import com.cloudstalls.market.dto.StallVO;
import com.cloudstalls.market.entity.StallCertificate;
import com.cloudstalls.market.service.CertificateService;
import com.cloudstalls.market.service.StallService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "商户端-摊位与证照")
@RestController
@RequestMapping("/api/v1/merchant")
@RequiredArgsConstructor
public class MerchantStallController {

    private final StallService stallService;
    private final CertificateService certificateService;

    @GetMapping("/stall")
    public Result<StallVO> myStall() {
        return Result.ok(stallService.myStall(UserContext.getUserId()));
    }

    @PutMapping("/stall")
    public Result<Void> update(@Valid @RequestBody MerchantStallUpdateRequest request) {
        stallService.updateByMerchant(UserContext.getUserId(), request);
        return Result.ok();
    }

    @GetMapping("/stall/certificates")
    public Result<List<StallCertificate>> certificates() {
        Long stallId = stallService.requireByOwner(UserContext.getUserId()).getId();
        return Result.ok(certificateService.listByStall(stallId));
    }

    @PostMapping("/stall/certificates")
    public Result<Long> saveCertificate(@Valid @RequestBody CertificateRequest request) {
        Long stallId = stallService.requireByOwner(UserContext.getUserId()).getId();
        return Result.ok(certificateService.save(stallId, request));
    }
}