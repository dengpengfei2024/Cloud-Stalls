package com.cloudstalls.market.controller;

import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.MarketVO;
import com.cloudstalls.market.dto.StallVO;
import com.cloudstalls.market.dto.TraceVO;
import com.cloudstalls.market.service.MarketService;
import com.cloudstalls.market.service.StallService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户端-市集与摊位")
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserMarketController {

    private final MarketService marketService;
    private final StallService stallService;

    @GetMapping("/markets")
    public Result<PageResult<MarketVO>> markets(PageQuery query,
                                                @RequestParam(required = false) String keyword) {
        return Result.ok(marketService.page(query, keyword, 1));
    }

    @GetMapping("/markets/{id}")
    public Result<MarketVO> marketDetail(@PathVariable Long id, HttpServletRequest request) {
        MarketVO vo = marketService.detail(id);
        if (vo.getStatus() == null || vo.getStatus() != 1) {
            throw new BizException(ErrorCode.NOT_FOUND, "市集不存在或已关闭");
        }
        stallService.recordMarketUv(id, visitor(request));
        return Result.ok(vo);
    }

    @GetMapping("/stalls")
    public Result<PageResult<StallVO>> stalls(PageQuery query,
                                              @RequestParam(required = false) Long marketId,
                                              @RequestParam(required = false) String category,
                                              @RequestParam(defaultValue = "false") boolean openOnly,
                                              @RequestParam(required = false) String keyword) {
        return Result.ok(stallService.userPage(query, marketId, category, openOnly, keyword));
    }

    @GetMapping("/stalls/{id}")
    public Result<StallVO> stallDetail(@PathVariable Long id, HttpServletRequest request) {
        StallVO vo = stallService.detail(id);
        if (vo == null || vo.getStatus() == null || vo.getStatus() != 1) {
            throw new BizException(ErrorCode.NOT_FOUND, "摊位不存在或未营业");
        }
        stallService.recordStallUv(id, visitor(request));
        return Result.ok(vo);
    }

    @GetMapping("/stalls/{id}/trace")
    public Result<TraceVO> trace(@PathVariable Long id) {
        return Result.ok(stallService.trace(id));
    }

    private String visitor(HttpServletRequest request) {
        Long userId = UserContext.getUserId();
        return userId != null ? "u:" + userId : "ip:" + request.getRemoteAddr();
    }
}