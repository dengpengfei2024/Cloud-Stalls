package com.cloudstalls.api.client;

import com.cloudstalls.api.dto.ProductDTO;
import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductClientFallback implements FallbackFactory<ProductClient> {

    @Override
    public ProductClient create(Throwable cause) {
        return new ProductClient() {
            @Override
            public Result<ProductDTO> getProduct(Long id) {
                return Result.fail(ErrorCode.THIRD_PARTY_TIMEOUT.getCode(), "商品服务不可用");
            }

            @Override
            public Result<List<ProductDTO>> batchGet(List<Long> ids) {
                return Result.fail(ErrorCode.THIRD_PARTY_TIMEOUT.getCode(), "商品服务不可用");
            }
        };
    }
}