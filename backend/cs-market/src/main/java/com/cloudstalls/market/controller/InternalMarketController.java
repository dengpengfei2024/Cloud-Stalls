package com.cloudstalls.market.controller;

import com.cloudstalls.api.dto.MarketDTO;
import com.cloudstalls.api.dto.MarketStatsDTO;
import com.cloudstalls.api.dto.StallDTO;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.TenantContext;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.MarketVO;
import com.cloudstalls.market.dto.StallVO;
import com.cloudstalls.market.service.MarketService;
import com.cloudstalls.market.service.MarketStatsService;
import com.cloudstalls.market.service.StallService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 内部接口：仅供服务间 Feign 调用，必须携带 X-Internal-Token
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalMarketController {

    private final StallService stallService;
    private final MarketService marketService;
    private final MarketStatsService marketStatsService;

    @GetMapping("/stalls/{id}")
    public Result<StallDTO> stall(@PathVariable Long id) {
        return Result.ok(toDTO(stallService.detail(id)));
    }

    @GetMapping("/stalls/owner/{userId}")
    public Result<StallDTO> stallByOwner(@PathVariable Long userId) {
        return Result.ok(toDTO(stallService.myStall(userId)));
    }

    @PostMapping("/stalls/{id}/credit")
    public Result<Integer> adjustCredit(@PathVariable Long id,
                                        @RequestParam int delta,
                                        @RequestParam String reason) {
        return Result.ok(stallService.adjustCredit(id, delta));
    }

    @GetMapping("/stalls/{id}/open")
    public Result<Boolean> openToday(@PathVariable Long id, @RequestParam String date) {
        LocalDate day = LocalDate.parse(date);
        if (!day.equals(LocalDate.now())) {
            return Result.ok(false);
        }
        return Result.ok(stallService.isOpenToday(id));
    }

    @GetMapping("/stalls/top")
    public Result<List<StallDTO>> top(@RequestParam Long marketId,
                                      @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(stallService.topStalls(marketId, limit).stream().map(this::toDTO).toList());
    }

    @GetMapping("/markets/{id}")
    public Result<MarketDTO> market(@PathVariable Long id) {
        return Result.ok(toDTO(marketService.detail(id)));
    }

    @GetMapping("/markets/{id}/stats")
    public Result<MarketStatsDTO> marketStats(@PathVariable Long id, @RequestParam String date) {
        return Result.ok(marketStatsService.stats(id, LocalDate.parse(date)));
    }

    @GetMapping("/markets/{id}/uv-trend")
    public Result<java.util.List<java.util.Map<String, Object>>> uvTrend(@PathVariable Long id,
                                                                        @RequestParam int days) {
        return Result.ok(marketStatsService.uvTrend(id, days));
    }

    private StallDTO toDTO(StallVO vo) {
        if (vo == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "摊位不存在");
        }
        StallDTO dto = new StallDTO();
        dto.setId(vo.getId());
        dto.setTenantId(TenantContext.getTenantId());
        dto.setMarketId(vo.getMarketId());
        dto.setZoneId(vo.getZoneId());
        dto.setOwnerUserId(vo.getOwnerUserId());
        dto.setCode(vo.getCode());
        dto.setName(vo.getName());
        dto.setCategory(vo.getCategory());
        dto.setCover(vo.getCover());
        dto.setIntro(vo.getIntro());
        dto.setStatus(vo.getStatus());
        dto.setCreditScore(vo.getCreditScore());
        dto.setSubscriptionType(vo.getSubscriptionType());
        dto.setSubscriptionExpire(vo.getSubscriptionExpire());
        dto.setMarketName(vo.getMarketName());
        return dto;
    }

    private MarketDTO toDTO(MarketVO vo) {
        MarketDTO dto = new MarketDTO();
        dto.setId(vo.getId());
        dto.setTenantId(TenantContext.getTenantId());
        dto.setName(vo.getName());
        dto.setAddress(vo.getAddress());
        dto.setOpenTime(vo.getOpenTime());
        dto.setCloseTime(vo.getCloseTime());
        dto.setCover(vo.getCover());
        dto.setIntro(vo.getIntro());
        dto.setStatus(vo.getStatus());
        return dto;
    }
}