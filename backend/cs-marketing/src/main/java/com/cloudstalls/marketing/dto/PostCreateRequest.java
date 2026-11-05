package com.cloudstalls.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class PostCreateRequest {

    @NotBlank(message = "内容不能为空")
    @Size(max = 1000, message = "内容最多 1000 字")
    private String content;

    private List<String> images;

    private Long marketId;

    private Long stallId;
}