package com.cloudstalls.api.client;

import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 账号升级是入驻的旁路动作：失败不阻塞审核通过，后续可由运营人工调整
 */
@Component
public class UserClientFallback implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        return id -> Result.ok();
    }
}