package com.cloudstalls.market.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CertificateRequest {

    /** BUSINESS_LICENSE / FOOD_PERMIT / HEALTH_CERT */
    @NotBlank(message = "证照类型不能为空")
    private String certType;

    private String certNo;

    private String fileUrl;

    private LocalDate expireDate;
}