package com.cloudstalls.common.config;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.cloudstalls.common.context.TenantContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

import java.util.Set;

/**
 * 多租户处理器：业务表自动拼接 tenant_id = ?
 * <p>
 * 忽略表分两类：
 * 1. 全局表（租户、用户、区域）或没有 tenant_id 字段的子表；
 * 2. 运维/幂等/消息表（平台级，不区分租户）。
 * </p>
 */
public class CsTenantLineHandler implements TenantLineHandler {

    private static final Set<String> IGNORE_TABLES = Set.of(
            "t_tenant", "t_user", "t_zone",
            "t_stall_slot", "t_order_item", "t_payment_record", "t_order_status_log",
            "t_user_coupon", "t_post_like", "t_follow",
            "t_idempotent", "t_mq_consume_log", "t_local_message",
            "t_ops_metric", "t_ops_slow_sql", "t_ops_alert", "t_ops_knowledge"
    );

    @Override
    public Expression getTenantId() {
        return new LongValue(TenantContext.getTenantId());
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        return tableName == null || IGNORE_TABLES.contains(tableName.toLowerCase());
    }
}