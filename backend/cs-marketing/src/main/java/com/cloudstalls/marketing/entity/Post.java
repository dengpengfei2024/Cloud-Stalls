package com.cloudstalls.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.cloudstalls.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 打卡笔记：0 待审 1 发布 2 屏蔽
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_post")
public class Post extends BaseEntity {

    private Long userId;
    private Long marketId;
    private Long stallId;
    private String content;
    private String images;
    private Integer likeCount;
    private Integer status;
}