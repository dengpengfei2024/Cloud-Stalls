package com.cloudstalls.marketing.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.marketing.dto.ActivitySaveRequest;
import com.cloudstalls.marketing.entity.Activity;
import com.cloudstalls.marketing.service.ActivityService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "活动")
@RestController
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping("/api/v1/user/activities")
    public Result<List<Activity>> userList(@RequestParam(required = false) Long marketId) {
        return Result.ok(activityService.userList(marketId));
    }

    @GetMapping("/api/v1/merchant/activities")
    public Result<List<Activity>> merchantList() {
        return Result.ok(activityService.merchantList(UserContext.getUserId()));
    }

    @PostMapping("/api/v1/merchant/activities")
    public Result<Long> create(@Valid @RequestBody ActivitySaveRequest request) {
        return Result.ok(activityService.create(UserContext.getUserId(), request));
    }
}