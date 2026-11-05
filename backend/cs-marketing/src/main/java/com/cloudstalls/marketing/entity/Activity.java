package com.cloudstalls.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_activity")
public class Activity extends BaseEntity {

    private Long stallId;
    private Long marketId;
    private String title;
    private String content;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 1 进行中 0 已结束/停用 */
    private Integer status;
}