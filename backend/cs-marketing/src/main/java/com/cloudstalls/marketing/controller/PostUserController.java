package com.cloudstalls.marketing.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.marketing.dto.PostCreateRequest;
import com.cloudstalls.marketing.dto.PostVO;
import com.cloudstalls.marketing.service.PostService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户端-打卡笔记")
@RestController
@RequestMapping("/api/v1/user/posts")
@RequiredArgsConstructor
public class PostUserController {

    private final PostService postService;

    @GetMapping
    public Result<PageResult<PostVO>> feed(PageQuery query,
                                           @RequestParam(required = false) Long marketId,
                                           @RequestParam(required = false) Long stallId) {
        return Result.ok(postService.feed(query, marketId, stallId));
    }

    @PostMapping
    public Result<Long> publish(@Valid @RequestBody PostCreateRequest request) {
        return Result.ok(postService.publish(UserContext.getUserId(), request));
    }

    @GetMapping("/mine")
    public Result<PageResult<PostVO>> mine(PageQuery query) {
        return Result.ok(postService.myPosts(UserContext.getUserId(), query));
    }

    @PostMapping("/{id}/like")
    public Result<Boolean> like(@PathVariable Long id) {
        return Result.ok(postService.like(UserContext.getUserId(), id));
    }

    @DeleteMapping("/{id}/like")
    public Result<Boolean> unlike(@PathVariable Long id) {
        return Result.ok(postService.unlike(UserContext.getUserId(), id));
    }
}