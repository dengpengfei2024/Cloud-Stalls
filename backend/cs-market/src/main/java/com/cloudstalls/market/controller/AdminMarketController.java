package com.cloudstalls.market.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.market.dto.MarketSaveRequest;
import com.cloudstalls.market.dto.MarketVO;
import com.cloudstalls.market.dto.ZoneSaveRequest;
import com.cloudstalls.market.entity.Zone;
import com.cloudstalls.market.service.MarketService;
import com.cloudstalls.market.service.ZoneService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理端-市集与区域")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminMarketController {

    private final MarketService marketService;
    private final ZoneService zoneService;

    @GetMapping("/markets")
    public Result<PageResult<MarketVO>> page(PageQuery query,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) Integer status) {
        return Result.ok(marketService.page(query, keyword, status));
    }

    @PostMapping("/markets")
    public Result<Long> create(@Valid @RequestBody MarketSaveRequest request) {
        return Result.ok(marketService.create(request));
    }

    @GetMapping("/markets/{id}")
    public Result<MarketVO> detail(@PathVariable Long id) {
        return Result.ok(marketService.detail(id));
    }

    @PutMapping("/markets/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody MarketSaveRequest request) {
        marketService.update(id, request);
        return Result.ok();
    }

    @DeleteMapping("/markets/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        marketService.delete(id);
        return Result.ok();
    }

    @GetMapping("/markets/{id}/zones")
    public Result<List<Zone>> zones(@PathVariable Long id) {
        return Result.ok(zoneService.listByMarket(id));
    }

    @PostMapping("/markets/{id}/zones")
    public Result<Long> createZone(@PathVariable Long id, @Valid @RequestBody ZoneSaveRequest request) {
        return Result.ok(zoneService.create(id, request));
    }

    @PutMapping("/zones/{id}")
    public Result<Void> updateZone(@PathVariable Long id, @Valid @RequestBody ZoneSaveRequest request) {
        zoneService.update(id, request);
        return Result.ok();
    }

    @DeleteMapping("/zones/{id}")
    public Result<Void> deleteZone(@PathVariable Long id) {
        zoneService.delete(id);
        return Result.ok();
    }
}