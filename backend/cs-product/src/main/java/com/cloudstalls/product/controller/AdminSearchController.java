package com.cloudstalls.product.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.product.config.SearchProperties;
import com.cloudstalls.product.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@Tag(name = "管理端-搜索索引")
@RestController
@RequestMapping("/api/v1/admin/search")
@RequiredArgsConstructor
public class AdminSearchController {

    private final ProductService productService;
    private final SearchProperties searchProperties;

    @PostMapping("/reindex")
    public Result<Map<String, Object>> reindex() {
        productService.reindexAll();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("index", searchProperties.getIndex());
        result.put("count", productService.searchIndexCount());
        return Result.ok(result);
    }

    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("enabled", searchProperties.isEnabled());
        result.put("hosts", searchProperties.getHosts());
        result.put("index", searchProperties.getIndex());
        result.put("docCount", productService.searchIndexCount());
        return Result.ok(result);
    }
}