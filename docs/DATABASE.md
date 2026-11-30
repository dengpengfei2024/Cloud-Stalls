# 数据模型

共 **33 张表**，建表脚本 [`backend/sql/01_schema.sql`](../backend/sql/01_schema.sql)，演示数据 [`backend/sql/02_seed_data.sql`](../backend/sql/02_seed_data.sql)（覆盖 29 张表）。

## 1. 分域清单

### 租户与用户

| 表 | 用途 | 关键约束 |
|---|---|---|
| `t_tenant` | 运营方（租户） | 全局表，不做租户隔离 |
| `t_user` | 用户：平台 / 运营 / 摊主 / 消费者 | `uk_phone`；`user_type` 1~4；`tenant_id` |

### 市集与摊位

| 表 | 用途 | 关键约束 |
|---|---|---|
| `t_market` | 市集 | `tenant_id` |
| `t_zone` | 市集区域 | `tenant_id` |
| `t_stall` | 摊位 | `tenant_id`、`owner_user_id` |
| `t_stall_certificate` | 摊位证照 | 与摊位一对一 |
| `t_stall_audit` | 入驻 / 变更审核记录 | 状态机字段 |
| `t_stall_subscription` | 摊位套餐（决定能否接单） | — |
| `t_stall_attendance` | 出勤记录（同时写 Redis Bitmap） | 摊位 + 日期 |

### 商品与产能

| 表 | 用途 | 关键约束 |
|---|---|---|
| `t_category` | 商品分类 | — |
| `t_product` | 商品 | `tenant_id`、`stall_id`、`daily_limit`（预留） |
| `t_stall_slot` | **时段产能**：摊位某天某时段的产能与已售 | `uk_stall_date_start(stall_id, slot_date, start_time)`、`idx_date` |

### 交易与资金

| 表 | 用途 | 关键约束 |
|---|---|---|
| `t_order` | 订单，状态 0~8 | `uk_order_no`、`uk_user_idem(user_id, idempotency_key)`、`idx_user_status`、`idx_stall_status` |
| `t_order_item` | 订单明细 | 子表，无独立租户字段 |
| `t_order_status_log` | 状态变更日志（审计流水） | 每次流转一条 |
| `t_payment_record` | 支付单，1 成功 → 3 已退款 | 与订单关联 |
| `t_refund_record` | 退款单，0 待审 / 1 退款中 / 2 已退 / 3 驳回 | 记录 `from_status` |
| `t_fund_flow` | 资金流水，**只增不改** | `flow_no` 唯一，`biz_no` 关联原始单据 |

### 营销与内容

| 表 | 用途 |
|---|---|
| `t_coupon` | 券模板（库存、有效期） |
| `t_user_coupon` | 用户券（未使用 / 已锁定 / 已使用 / 已过期） |
| `t_activity` | 活动 |
| `t_post` | 笔记 |
| `t_post_like` | 点赞 |
| `t_follow` | 关注关系 |

### 治理与运维

| 表 | 用途 |
|---|---|
| `t_credit_rule` | 信用规则 |
| `t_credit_record` | 信用记录 |
| `t_ops_metric` | 指标采集快照 |
| `t_ops_slow_sql` | 慢 SQL 与诊断结果 |
| `t_ops_alert` | 告警记录 |
| `t_ops_knowledge` | 运维知识库 |

### 通用可靠性

| 表 | 用途 | 关键约束 |
|---|---|---|
| `t_local_message` | 本地消息表（事务性 Outbox） | `msg_id`、`status`、`retry_count`、`next_retry_time` |
| `t_mq_consume_log` | 消费去重 | `uk(msg_id, consumer)` |
| `t_idempotent` | 通用幂等记录（**当前未接入**，遗留表） | `uk_idem_key` |

## 2. 隔离与索引策略

- **多租户**：绝大多数表带 `tenant_id`，由 MyBatis-Plus 租户插件自动拼接条件；以下 17 张表在忽略清单中：`t_tenant`、`t_user`、`t_zone`、`t_stall_slot`、`t_order_item`、`t_payment_record`、`t_order_status_log`、`t_user_coupon`、`t_post_like`、`t_follow`、`t_idempotent`、`t_mq_consume_log`、`t_local_message`、`t_ops_metric`、`t_ops_slow_sql`、`t_ops_alert`、`t_ops_knowledge`。
- **逻辑删除**：需要保留历史的表使用 `deleted` 字段，查询默认过滤。
- **索引**：交易类表按「用户 + 状态」「摊位 + 状态」建联合索引；时段表按 `slot_date` 建普通索引；所有状态流转查询都命中「单号 / 主键」。
- **幂等**：能用业务键表达的重复，一律使用唯一索引兜底，而不是只靠代码判断。

## 3. 初始化

```bash
mysql -h127.0.0.1 -uroot -p cloud_stalls < backend/sql/01_schema.sql
mysql -h127.0.0.1 -uroot -p cloud_stalls < backend/sql/02_seed_data.sql
```

`02_seed_data.sql` 使用 `CURDATE()` / `NOW()` 生成相对日期，**每天需要重新导入一次**，否则「今天的时段」会为空，消费者看不到可下单时段。

> 种子数据中的手机号、联系人姓名、商户名称均为虚构演示数据。