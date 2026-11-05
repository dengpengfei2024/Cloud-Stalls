package com.cloudstalls.marketing.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.marketing.dto.CouponVO;
import com.cloudstalls.marketing.dto.UserCouponVO;
import com.cloudstalls.marketing.service.CouponService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "用户端-优惠券")
@RestController
@RequestMapping("/api/v1/user/coupons")
@RequiredArgsConstructor
public class CouponUserController {

    private final CouponService couponService;

    @GetMapping
    public Result<List<UserCouponVO>> mine(@RequestParam(required = false) Integer status) {
        return Result.ok(couponService.myCoupons(UserContext.getUserId(), status));
    }

    @GetMapping("/available")
    public Result<List<CouponVO>> available(@RequestParam(required = false) Long stallId) {
        return Result.ok(couponService.available(UserContext.getUserId(), stallId));
    }

    @PostMapping("/{id}/receive")
    public Result<Long> receive(@PathVariable Long id) {
        return Result.ok(couponService.receive(UserContext.getUserId(), id));
    }
}