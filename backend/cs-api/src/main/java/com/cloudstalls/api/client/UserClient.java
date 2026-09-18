package com.cloudstalls.api.client;

import com.cloudstalls.common.api.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 账号服务内部接口：入驻审核通过后把消费者升级为摊主
 */
@FeignClient(name = "cs-user", path = "/internal", fallbackFactory = UserClientFallback.class)
public interface UserClient {

    @PostMapping("/users/{id}/upgrade-owner")
    Result<Void> upgradeOwner(@PathVariable("id") Long id);
}