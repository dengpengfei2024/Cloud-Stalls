package com.cloudstalls.market.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 证照台账：营业执照 / 食品经营许可证 / 健康证
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_stall_certificate")
public class StallCertificate extends BaseEntity {

    private Long stallId;
    private String certType;
    private String certNo;
    private String fileUrl;
    private LocalDate expireDate;
    /** 0 待核验 1 有效 2 即将到期 3 已过期 */
    private Integer status;
}