package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.ProductDTO;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 商品服务内部接口
 */
@FeignClient(name = "cs-product", path = "/internal", fallbackFactory = ProductClientFallback.class)
public interface ProductClient {

    @GetMapping("/products/{id}")
    Result<ProductDTO> getProduct(@PathVariable("id") Long id);

    @PostMapping("/products/batch")
    Result<List<ProductDTO>> batchGet(@RequestBody List<Long> ids);
}