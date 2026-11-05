package com.cloudstalls.marketing.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PostAuditRequest {

    /** 1 通过发布 2 屏蔽 */
    @NotNull(message = "审核结果不能为空")
    private Integer status;
}