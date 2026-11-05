package com.cloudstalls.marketing.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.marketing.service.FollowService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "用户端-关注")
@RestController
@RequestMapping("/api/v1/user/follows")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(followService.list(UserContext.getUserId()));
    }

    @PostMapping
    public Result<Void> follow(@RequestParam Long stallId) {
        followService.follow(UserContext.getUserId(), stallId);
        return Result.ok();
    }

    @DeleteMapping("/{stallId}")
    public Result<Void> unfollow(@PathVariable Long stallId) {
        followService.unfollow(UserContext.getUserId(), stallId);
        return Result.ok();
    }
}