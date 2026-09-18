package com.cloudstalls.api.util;

import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.exception.BizException;

/**
 * 统一解包 Feign 返回值：code != 0 直接抛业务异常，避免 null 穿透
 */
public final class FeignResults {

    private FeignResults() {
    }

    public static <T> T require(Result<T> result) {
        if (result == null) {
            throw new BizException(ErrorCode.THIRD_PARTY_TIMEOUT);
        }
        if (!result.isSuccess()) {
            throw new BizException(result.getCode(), result.getMessage());
        }
        return result.getData();
    }
}