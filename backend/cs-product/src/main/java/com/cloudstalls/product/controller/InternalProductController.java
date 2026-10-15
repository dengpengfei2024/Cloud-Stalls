package com.cloudstalls.product.controller;

import com.cloudstalls.api.dto.ProductDTO;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.product.entity.Product;
import com.cloudstalls.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/products")
@RequiredArgsConstructor
public class InternalProductController {

    private final ProductService productService;

    @GetMapping("/{id}")
    public Result<ProductDTO> get(@PathVariable Long id) {
        return Result.ok(toDTO(productService.require(id)));
    }

    @PostMapping("/batch")
    public Result<List<ProductDTO>> batch(@RequestBody List<Long> ids) {
        return Result.ok(productService.batch(ids).stream().map(this::toDTO).toList());
    }

    private ProductDTO toDTO(Product product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setStallId(product.getStallId());
        dto.setCategoryId(product.getCategoryId());
        dto.setName(product.getName());
        dto.setCover(product.getCover());
        dto.setPrice(product.getPrice());
        dto.setUnit(product.getUnit());
        dto.setIntro(product.getIntro());
        dto.setDailyLimit(product.getDailyLimit());
        dto.setStatus(product.getStatus());
        return dto;
    }
}