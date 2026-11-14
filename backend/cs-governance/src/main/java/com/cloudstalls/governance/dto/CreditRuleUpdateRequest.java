package com.cloudstalls.governance.dto;

import lombok.Data;

@Data
public class CreditRuleUpdateRequest {

    private Integer scoreDelta;

    /** 1 启用 0 停用 */
    private Integer enabled;

    private String remark;
}