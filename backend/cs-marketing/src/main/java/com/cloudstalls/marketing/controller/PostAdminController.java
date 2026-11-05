package com.cloudstalls.marketing.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.marketing.dto.PostAuditRequest;
import com.cloudstalls.marketing.dto.PostVO;
import com.cloudstalls.marketing.service.PostService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理端-内容审核")
@RestController
@RequestMapping("/api/v1/admin/posts")
@RequiredArgsConstructor
public class PostAdminController {

    private final PostService postService;

    @GetMapping
    public Result<PageResult<PostVO>> page(PageQuery query,
                                           @RequestParam(required = false) Integer status) {
        return Result.ok(postService.adminPage(query, status));
    }

    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody PostAuditRequest request) {
        postService.audit(id, request.getStatus());
        return Result.ok();
    }
}