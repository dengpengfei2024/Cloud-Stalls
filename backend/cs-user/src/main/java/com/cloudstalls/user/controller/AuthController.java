package com.cloudstalls.user.controller;

import com.cloudstalls.common.api.Result;
import com.cloudstalls.user.dto.LoginRequest;
import com.cloudstalls.user.dto.LoginVO;
import com.cloudstalls.user.dto.SendCodeRequest;
import com.cloudstalls.user.dto.SendCodeVO;
import com.cloudstalls.user.dto.UserVO;
import com.cloudstalls.user.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 三端统一认证：只有手机号 + 验证码，不引入密码/第三方登录
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "发送短信验证码（60s 限频，开发期回显）")
    @PostMapping("/sms-code")
    public Result<SendCodeVO> sendCode(@Valid @RequestBody SendCodeRequest request) {
        return Result.ok(authService.sendCode(request.getPhone()));
    }

    @Operation(summary = "登录：手机号 + 验证码换取 JWT")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request.getPhone(), request.getCode()));
    }

    @Operation(summary = "登出：递增 token 版本号，旧 token 立即失效")
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @Operation(summary = "当前用户信息")
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.ok(authService.me());
    }
}