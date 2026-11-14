package com.cloudstalls.ops.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 慢 SQL 记录与诊断建议
 */
@Data
@TableName("t_ops_slow_sql")
public class OpsSlowSql {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String sqlText;
    private String dbName;
    /** 执行耗时（毫秒） */
    private BigDecimal executeTime;
    private Long rowsExamined;
    private Long rowsSent;
    private String analyzeResult;
    private String suggestion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}