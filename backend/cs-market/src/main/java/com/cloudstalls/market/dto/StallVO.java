package com.cloudstalls.market.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class StallVO {

    private Long id;
    private Long marketId;
    private String marketName;
    private Long zoneId;
    private String zoneName;
    private Long ownerUserId;
    private String code;
    private String name;
    private String category;
    private String cover;
    private List<String> images;
    private String intro;
    private Integer status;
    private Integer creditScore;
    private Integer subscriptionType;
    private LocalDateTime subscriptionExpire;
    /** 今日是否出摊 */
    private Boolean openToday;
    /** 证照是否全部有效（追溯页展示） */
    private Boolean certificateValid;
}