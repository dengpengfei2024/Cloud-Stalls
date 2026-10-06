package com.cloudstalls.market.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 摊主自助维护摊位信息：不能改编号、状态、归属
 */
@Data
public class MerchantStallUpdateRequest {

    @Size(max = 64, message = "摊位名称过长")
    private String name;

    private String category;

    private String cover;

    private List<String> images;

    @Size(max = 1000, message = "简介过长")
    private String intro;
}