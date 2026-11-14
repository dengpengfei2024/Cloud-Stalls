package com.cloudstalls.ops.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class KnowledgeQueryRequest {

    @NotBlank(message = "问题不能为空")
    private String question;
}