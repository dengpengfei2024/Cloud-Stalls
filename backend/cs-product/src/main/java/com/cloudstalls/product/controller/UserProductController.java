package com.cloudstalls.product.controller;

import com.cloudstalls.common.api.PageResult;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.dto.PageQuery;
import com.cloudstalls.product.dto.ProductVO;
import com.cloudstalls.product.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "用户端-商品与搜索")
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserProductController {

    private final ProductService productService;

    @GetMapping("/stalls/{id}/products")
    public Result<List<ProductVO>> byStall(@PathVariable Long id) {
        return Result.ok(productService.listByStall(id));
    }

    @GetMapping("/products/{id}")
    public Result<ProductVO> detail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    @GetMapping("/search")
    public Result<PageResult<ProductVO>> search(PageQuery query,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Long stallId) {
        return Result.ok(productService.search(query, keyword, stallId));
    }
}