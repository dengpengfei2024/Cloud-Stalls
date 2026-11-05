package com.cloudstalls.marketing.controller;

import com.cloudstalls.api.dto.RankItemDTO;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.marketing.service.RankService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "榜单")
@RestController
@RequiredArgsConstructor
public class RankController {

    private final RankService rankService;

    @GetMapping("/api/v1/user/rank/hot")
    public Result<List<RankItemDTO>> hot(@RequestParam(required = false) String date,
                                         @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(rankService.hotRank(date, limit));
    }

    @GetMapping("/internal/rank/hot")
    public Result<List<RankItemDTO>> internalHot(@RequestParam(required = false) String date,
                                                 @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(rankService.hotRank(date, limit));
    }
}