package com.cloudstalls.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 发送验证码返回：开发期 mock=true 时直接回显验证码，便于联调
 */
@Data
@AllArgsConstructor
public class SendCodeVO {

    private boolean mock;

    private String code;

    private int expireSeconds;
}