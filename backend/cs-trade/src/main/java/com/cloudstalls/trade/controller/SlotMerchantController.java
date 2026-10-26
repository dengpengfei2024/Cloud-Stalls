package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.trade.dto.SlotSaveRequest;
import com.cloudstalls.trade.dto.SlotUpdateRequest;
import com.cloudstalls.trade.dto.SlotVO;
import com.cloudstalls.trade.service.SlotService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "商户端-时段产能")
@RestController
@RequestMapping("/api/v1/merchant/slots")
@RequiredArgsConstructor
public class SlotMerchantController {

    private final SlotService slotService;

    @GetMapping
    public Result<List<SlotVO>> list(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(slotService.merchantSlots(UserContext.getUserId(), date));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody SlotSaveRequest request) {
        return Result.ok(slotService.create(UserContext.getUserId(), request));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SlotUpdateRequest request) {
        slotService.update(UserContext.getUserId(), id, request);
        return Result.ok();
    }
}