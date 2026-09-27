package com.cloudstalls.user.dto;

import lombok.Data;

@Data
public class LoginVO {

    private String token;
    private String tokenType = "Bearer";
    private long expiresIn;
    private UserVO user;
}