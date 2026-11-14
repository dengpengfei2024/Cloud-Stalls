package com.cloudstalls.ops.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 运维知识库：RAG 的文档来源（本期用关键词检索，后续接 Spring AI 向量检索）
 */
@Data
@TableName("t_ops_knowledge")
public class OpsKnowledge {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;
    private String content;
    private String tags;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}