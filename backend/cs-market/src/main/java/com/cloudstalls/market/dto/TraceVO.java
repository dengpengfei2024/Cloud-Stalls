package com.cloudstalls.market.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 一摊一码 · 资质追溯：只展示"是否有效"，不返回证件原图与证件号
 */
@Data
public class TraceVO {

    private Long stallId;
    private String stallName;
    private String stallCode;
    private String marketName;
    private Integer creditScore;
    private String creditLevel;
    private Boolean openToday;
    private List<CertItem> certificates = new ArrayList<>();

    @Data
    public static class CertItem {
        private String certType;
        private String certName;
        private LocalDate expireDate;
        private Integer status;
    }
}