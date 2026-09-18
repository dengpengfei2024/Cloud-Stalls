package com.cloudstalls.api.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 榜单条目：score 为热销单量或信用分
 */
@Data
public class RankItemDTO implements Serializable {

    private Long stallId;
    private String stallName;
    private double score;

    public RankItemDTO() {
    }

    public RankItemDTO(Long stallId, double score) {
        this.stallId = stallId;
        this.score = score;
    }
}