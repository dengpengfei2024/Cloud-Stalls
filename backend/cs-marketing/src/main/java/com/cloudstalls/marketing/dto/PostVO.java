package com.cloudstalls.marketing.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class PostVO {

    private Long id;
    private Long userId;
    private Long marketId;
    private Long stallId;
    private String stallName;
    private String content;
    private List<String> images = new ArrayList<>();
    private Integer likeCount;
    private Boolean liked;
    private Integer status;
    private LocalDateTime createTime;
}