package com.cloudstalls.governance.controller;

import com.cloudstalls.api.dto.RankItemDTO;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.governance.service.DashboardService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "管理端-经营看板")
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
public class DashboardAdminController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview(@RequestParam(required = false) Long marketId,
                                                @RequestParam(required = false) String date) {
        return Result.ok(dashboardService.overview(marketId, date));
    }

    @GetMapping("/traffic")
    public Result<List<Map<String, Object>>> traffic(@RequestParam(required = false) Long marketId,
                                                     @RequestParam(defaultValue = "7") int days) {
        return Result.ok(dashboardService.traffic(marketId, days));
    }

    @GetMapping("/stalls/rank")
    public Result<List<RankItemDTO>> rank(@RequestParam(required = false) String date,
                                          @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(dashboardService.stallRank(date, limit));
    }
}