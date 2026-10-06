package com.cloudstalls.market.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ZoneSaveRequest {

    @NotBlank(message = "区域名称不能为空")
    private String name;

    private Integer sort = 0;
}