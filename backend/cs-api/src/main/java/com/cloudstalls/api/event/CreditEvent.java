package com.cloudstalls.api.event;

import lombok.Data;

import java.io.Serializable;

/**
 * 信用事件：出勤、准时出餐、抽检等，由业务方发出，治理服务按规则算分
 */
@Data
public class CreditEvent implements Serializable {

    private Long tenantId;
    private Long stallId;
    /** 规则编码，对应 t_credit_rule.code */
    private String ruleCode;
    private String bizType;
    private String bizId;
    private String remark;
}