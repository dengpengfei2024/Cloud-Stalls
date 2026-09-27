package com.cloudstalls.user.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.user.dto.UpdateProfileRequest;
import com.cloudstalls.user.dto.UserVO;
import com.cloudstalls.user.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "个人资料")
@RestController
@RequestMapping("/api/v1/user/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final AuthService authService;

    @GetMapping
    public Result<UserVO> profile() {
        return Result.ok(authService.me());
    }

    @PutMapping
    public Result<UserVO> update(@Valid @RequestBody UpdateProfileRequest request) {
        return Result.ok(authService.updateProfile(request.getNickname(), request.getAvatar()));
    }
}