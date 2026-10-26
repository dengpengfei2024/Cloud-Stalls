package com.cloudstalls.trade.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.trade.dto.SlotVO;
import com.cloudstalls.trade.service.SlotService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "用户端-可售时段")
@RestController
@RequestMapping("/api/v1/user/stalls")
@RequiredArgsConstructor
public class SlotUserController {

    private final SlotService slotService;

    @GetMapping("/{stallId}/slots")
    public Result<List<SlotVO>> slots(
            @PathVariable Long stallId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(slotService.userSlots(stallId, date));
    }
}