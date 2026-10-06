package com.cloudstalls.market.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 摊位：市集内的经营单元
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_stall")
public class Stall extends BaseEntity {

    private Long marketId;
    private Long zoneId;
    private Long ownerUserId;
    /** 摊位编号，市集内唯一 */
    private String code;
    private String name;
    private String category;
    private String cover;
    /** JSON 数组字符串 */
    private String images;
    private String intro;
    /** 0 待审核 1 营业 2 停业 3 关闭 */
    private Integer status;
    private Integer creditScore;
    /** 1 展示版 2 经营版 */
    private Integer subscriptionType;
    private LocalDateTime subscriptionExpire;
}