package com.cloudstalls.market.dto;

import lombok.Data;

@Data
public class AuditRemarkRequest {

    private String remark;

    /** 审核通过时可选：指定摊位编号，不传则自动生成 */
    private String code;
}