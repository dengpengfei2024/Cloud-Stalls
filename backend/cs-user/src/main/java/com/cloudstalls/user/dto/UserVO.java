package com.cloudstalls.user.dto;

import lombok.Data;

@Data
public class UserVO {

    private Long id;
    private Long tenantId;
    private String phone;
    private String nickname;
    private String avatar;
    private Integer userType;
    private Integer status;
}