package com.cloudstalls.user.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.user.entity.User;
import com.cloudstalls.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部接口：入驻审核通过后升级账号类型
 */
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserMapper userMapper;

    @PostMapping("/{id}/upgrade-owner")
    public Result<Void> upgradeOwner(@PathVariable Long id) {
        User user = userMapper.selectById(id);
        if (user != null && user.getUserType() != null && user.getUserType() == 4) {
            user.setUserType(3);
            userMapper.updateById(user);
        }
        return Result.ok();
    }
}