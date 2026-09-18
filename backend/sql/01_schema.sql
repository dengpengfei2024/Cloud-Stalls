-- ============================================================
-- 云上小摊 CloudStalls · 建表脚本（MySQL 8.0）
-- 说明：开发期为单库、按服务划分表；生产可按服务拆库。
-- 通用字段：id BIGINT 自增、create_time/update_time、deleted 逻辑删除
-- ============================================================
CREATE DATABASE IF NOT EXISTS cloud_stalls
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE cloud_stalls;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 租户与账号
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_tenant;
CREATE TABLE t_tenant (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '租户ID',
    name        VARCHAR(64)  NOT NULL COMMENT '运营方名称',
    contact     VARCHAR(32)  COMMENT '联系人',
    phone       VARCHAR(20)  COMMENT '联系电话',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    UNIQUE KEY uk_phone (phone)
) ENGINE = InnoDB COMMENT '租户（市集运营方）';

DROP TABLE IF EXISTS t_user;
CREATE TABLE t_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       COMMENT '所属租户，平台超管为空',
    phone       VARCHAR(20)  NOT NULL COMMENT '手机号（登录账号）',
    nickname    VARCHAR(64),
    avatar      VARCHAR(255),
    user_type   TINYINT      NOT NULL COMMENT '1平台管理 2运营方管理 3摊主 4消费者',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    UNIQUE KEY uk_phone (phone),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB COMMENT '统一账号';

-- ------------------------------------------------------------
-- 2. 市集与摊位
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_market;
CREATE TABLE t_market (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    name        VARCHAR(64)  NOT NULL,
    address     VARCHAR(255),
    open_time   TIME         COMMENT '每日开始营业',
    close_time  TIME         COMMENT '每日结束营业',
    cover       VARCHAR(255),
    intro       TEXT,
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1营业 0关闭',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB COMMENT '市集';

DROP TABLE IF EXISTS t_zone;
CREATE TABLE t_zone (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    market_id   BIGINT      NOT NULL,
    name        VARCHAR(32) NOT NULL COMMENT 'A区/美食区/文创区',
    sort        INT         NOT NULL DEFAULT 0,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT     NOT NULL DEFAULT 0,
    KEY idx_market (market_id)
) ENGINE = InnoDB COMMENT '市集区域';

DROP TABLE IF EXISTS t_stall;
CREATE TABLE t_stall (
    id                  BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id           BIGINT       NOT NULL,
    market_id           BIGINT       NOT NULL,
    zone_id             BIGINT,
    owner_user_id       BIGINT       COMMENT '摊主账号ID',
    code                VARCHAR(32)  NOT NULL COMMENT '摊位编号（市集内唯一）',
    name                VARCHAR(64)  NOT NULL,
    category            VARCHAR(32)  COMMENT '美食/饮品/文创/服务',
    cover               VARCHAR(255),
    images              JSON         COMMENT '图片列表',
    intro               TEXT,
    status              TINYINT      NOT NULL DEFAULT 0 COMMENT '0待审核 1营业 2停业 3关闭',
    credit_score        INT          NOT NULL DEFAULT 100 COMMENT '信用分 0~120',
    subscription_type   TINYINT      NOT NULL DEFAULT 1 COMMENT '1展示版 2经营版',
    subscription_expire DATETIME     COMMENT '套餐到期',
    create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted             TINYINT      NOT NULL DEFAULT 0,
    UNIQUE KEY uk_market_code (market_id, code),
    KEY idx_tenant_market (tenant_id, market_id),
    KEY idx_owner (owner_user_id),
    KEY idx_status (status)
) ENGINE = InnoDB COMMENT '摊位';

DROP TABLE IF EXISTS t_stall_certificate;
CREATE TABLE t_stall_certificate (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    stall_id    BIGINT       NOT NULL,
    cert_type   VARCHAR(32)  NOT NULL COMMENT 'BUSINESS_LICENSE/FOOD_PERMIT/HEALTH_CERT',
    cert_no     VARCHAR(64),
    file_url    VARCHAR(255),
    expire_date DATE,
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0待核验 1有效 2即将到期 3已过期',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    UNIQUE KEY uk_stall_type (stall_id, cert_type),
    KEY idx_expire (expire_date)
) ENGINE = InnoDB COMMENT '摊位证照';

DROP TABLE IF EXISTS t_stall_audit;
CREATE TABLE t_stall_audit (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id     BIGINT       NOT NULL,
    market_id     BIGINT       NOT NULL,
    apply_user_id BIGINT       NOT NULL,
    stall_name    VARCHAR(64)  NOT NULL,
    category      VARCHAR(32),
    contact_phone VARCHAR(20),
    material      VARCHAR(1000),
    status        TINYINT      NOT NULL DEFAULT 0 COMMENT '0待审 1通过 2驳回',
    remark        VARCHAR(255),
    audit_time    DATETIME,
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_status (status),
    KEY idx_apply_user (apply_user_id)
) ENGINE = InnoDB COMMENT '入驻审核';

DROP TABLE IF EXISTS t_stall_attendance;
CREATE TABLE t_stall_attendance (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id     BIGINT   NOT NULL,
    market_id     BIGINT   NOT NULL,
    stall_id      BIGINT   NOT NULL,
    work_date     DATE     NOT NULL,
    check_in_time DATETIME,
    status        TINYINT  NOT NULL COMMENT '1出摊 0未出摊 2请假',
    source        TINYINT  NOT NULL DEFAULT 1 COMMENT '1打卡 2系统判定',
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_stall_date (stall_id, work_date),
    KEY idx_market_date (market_id, work_date)
) ENGINE = InnoDB COMMENT '出摊记录';

DROP TABLE IF EXISTS t_stall_subscription;
CREATE TABLE t_stall_subscription (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT        NOT NULL,
    stall_id     BIGINT        NOT NULL,
    package_type TINYINT       NOT NULL COMMENT '1展示版 2经营版',
    start_time   DATETIME      NOT NULL,
    end_time     DATETIME      NOT NULL,
    amount       DECIMAL(10,2) NOT NULL DEFAULT 0,
    status       TINYINT       NOT NULL DEFAULT 1,
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_stall (stall_id)
) ENGINE = InnoDB COMMENT '套餐订阅流水';

-- ------------------------------------------------------------
-- 3. 商品
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_category;
CREATE TABLE t_category (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT      NOT NULL,
    name        VARCHAR(32) NOT NULL,
    sort        INT         NOT NULL DEFAULT 0,
    status      TINYINT     NOT NULL DEFAULT 1,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT     NOT NULL DEFAULT 0
) ENGINE = InnoDB COMMENT '商品类目';

DROP TABLE IF EXISTS t_product;
CREATE TABLE t_product (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT        NOT NULL,
    stall_id     BIGINT        NOT NULL,
    category_id  BIGINT,
    name         VARCHAR(64)   NOT NULL,
    cover        VARCHAR(255),
    images       JSON,
    price        DECIMAL(10,2) NOT NULL,
    origin_price DECIMAL(10,2) COMMENT '划线价',
    unit         VARCHAR(16)   COMMENT '份/杯/串',
    intro        VARCHAR(500),
    daily_limit  INT           COMMENT '日限售，0 不限',
    sort         INT           NOT NULL DEFAULT 0,
    status       TINYINT       NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT       NOT NULL DEFAULT 0,
    KEY idx_stall_status (stall_id, status),
    KEY idx_tenant (tenant_id)
) ENGINE = InnoDB COMMENT '商品';

-- ------------------------------------------------------------
-- 4. 交易
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_stall_slot;
CREATE TABLE t_stall_slot (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    stall_id    BIGINT   NOT NULL,
    slot_date   DATE     NOT NULL,
    start_time  TIME     NOT NULL,
    end_time    TIME     NOT NULL,
    capacity    INT      NOT NULL COMMENT '产能上限（单量）',
    sold        INT      NOT NULL DEFAULT 0 COMMENT '已售，异步校准，实时以 Redis 为准',
    status      TINYINT  NOT NULL DEFAULT 1 COMMENT '1开放 0关闭',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_stall_date_start (stall_id, slot_date, start_time),
    KEY idx_date (slot_date)
) ENGINE = InnoDB COMMENT '摊位时段产能';

DROP TABLE IF EXISTS t_order;
CREATE TABLE t_order (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no         VARCHAR(32)   NOT NULL COMMENT '业务单号',
    tenant_id        BIGINT        NOT NULL,
    user_id          BIGINT        NOT NULL,
    market_id        BIGINT        NOT NULL,
    stall_id         BIGINT        NOT NULL,
    slot_id          BIGINT        COMMENT '时段ID',
    pickup_no        INT           COMMENT '取餐号',
    total_amount     DECIMAL(10,2) NOT NULL,
    discount_amount  DECIMAL(10,2) NOT NULL DEFAULT 0,
    pay_amount       DECIMAL(10,2) NOT NULL,
    user_coupon_id   BIGINT        COMMENT '使用的用户券',
    status           TINYINT       NOT NULL COMMENT '0待支付 1已支付 2已接单 3制作中 4待取餐 5已完成 6已取消 7退款中 8已退款',
    pay_channel      VARCHAR(16),
    pay_time         DATETIME,
    finish_time      DATETIME,
    refund_time      DATETIME,
    cancel_time      DATETIME,
    cancel_reason    VARCHAR(128),
    remark           VARCHAR(255),
    idempotency_key  VARCHAR(64)   COMMENT '客户端幂等键',
    create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted          TINYINT       NOT NULL DEFAULT 0,
    UNIQUE KEY uk_order_no (order_no),
    UNIQUE KEY uk_user_idem (user_id, idempotency_key),
    KEY idx_user_status (user_id, status),
    KEY idx_stall_status (stall_id, status),
    KEY idx_create (create_time),
    KEY idx_market_create (market_id, create_time)
) ENGINE = InnoDB COMMENT '订单';

DROP TABLE IF EXISTS t_order_item;
CREATE TABLE t_order_item (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id      BIGINT        NOT NULL,
    product_id    BIGINT        NOT NULL,
    product_name  VARCHAR(64)   NOT NULL,
    product_cover VARCHAR(255),
    price         DECIMAL(10,2) NOT NULL,
    quantity      INT           NOT NULL,
    amount        DECIMAL(10,2) NOT NULL,
    snapshot      JSON          COMMENT '下单快照',
    create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_order (order_id)
) ENGINE = InnoDB COMMENT '订单明细';

DROP TABLE IF EXISTS t_order_status_log;
CREATE TABLE t_order_status_log (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no    VARCHAR(32) NOT NULL,
    from_status INT,
    to_status   INT,
    operator    VARCHAR(32),
    remark      VARCHAR(255),
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_order_no (order_no)
) ENGINE = InnoDB COMMENT '订单状态流转日志';

DROP TABLE IF EXISTS t_payment_record;
CREATE TABLE t_payment_record (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no      VARCHAR(32)   NOT NULL,
    channel       VARCHAR(16)   NOT NULL COMMENT 'WECHAT/ALIPAY/MOCK',
    trade_no      VARCHAR(64)   COMMENT '第三方交易号',
    amount        DECIMAL(10,2) NOT NULL,
    status        TINYINT       NOT NULL COMMENT '0待支付 1成功 2失败 3已退款',
    callback_time DATETIME,
    raw           JSON          COMMENT '回调原文',
    create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_trade_no (trade_no),
    KEY idx_order (order_no)
) ENGINE = InnoDB COMMENT '支付流水';

DROP TABLE IF EXISTS t_refund_record;
CREATE TABLE t_refund_record (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT        NOT NULL,
    order_no     VARCHAR(32)   NOT NULL,
    refund_no    VARCHAR(64)   NOT NULL,
    user_id      BIGINT        NOT NULL,
    stall_id     BIGINT        NOT NULL,
    amount       DECIMAL(10,2) NOT NULL,
    reason       VARCHAR(255),
    status       TINYINT       NOT NULL DEFAULT 0 COMMENT '0待审核 1退款中 2已退款 3已驳回/已撤销',
    from_status  TINYINT       COMMENT '申请退款前的订单状态',
    channel      VARCHAR(16)   NOT NULL DEFAULT 'MOCK',
    audit_remark VARCHAR(255),
    operator     VARCHAR(32),
    apply_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    audit_time   DATETIME,
    refund_time  DATETIME,
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_refund_no (refund_no),
    KEY idx_order (order_no),
    KEY idx_status (status),
    KEY idx_stall_time (stall_id, create_time)
) ENGINE = InnoDB COMMENT '退款流水';

DROP TABLE IF EXISTS t_fund_flow;
CREATE TABLE t_fund_flow (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT        NOT NULL,
    flow_no     VARCHAR(64)   NOT NULL,
    order_no    VARCHAR(32)   NOT NULL,
    user_id     BIGINT,
    stall_id    BIGINT,
    market_id   BIGINT,
    type        TINYINT       NOT NULL COMMENT '1支付入账 2退款出账',
    direction   TINYINT       NOT NULL COMMENT '1收入 2支出',
    amount      DECIMAL(10,2) NOT NULL,
    channel     VARCHAR(16),
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '1成功 2失败',
    biz_no      VARCHAR(64)   COMMENT '支付流水号/退款单号',
    remark      VARCHAR(255),
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_flow_no (flow_no),
    KEY idx_order (order_no),
    KEY idx_stall_time (stall_id, create_time),
    KEY idx_type_time (type, create_time)
) ENGINE = InnoDB COMMENT '资金流水（支付/退款）';

-- ------------------------------------------------------------
-- 5. 营销与内容
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_coupon;
CREATE TABLE t_coupon (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id        BIGINT        NOT NULL,
    stall_id         BIGINT        NOT NULL DEFAULT 0 COMMENT '0=平台券',
    name             VARCHAR(64)   NOT NULL,
    type             TINYINT       NOT NULL COMMENT '1满减 2折扣',
    threshold_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '门槛',
    discount_amount  DECIMAL(10,2) COMMENT '满减金额',
    discount_rate    DECIMAL(4,2)  COMMENT '折扣率，如 0.85',
    total            INT           NOT NULL COMMENT '发行量',
    remain           INT           NOT NULL COMMENT '剩余（异步校准）',
    per_user_limit   INT           NOT NULL DEFAULT 1,
    valid_start      DATETIME      NOT NULL,
    valid_end        DATETIME      NOT NULL,
    status           TINYINT       NOT NULL DEFAULT 1,
    create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted          TINYINT       NOT NULL DEFAULT 0,
    KEY idx_stall (stall_id)
) ENGINE = InnoDB COMMENT '优惠券模板';

DROP TABLE IF EXISTS t_user_coupon;
CREATE TABLE t_user_coupon (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id      BIGINT   NOT NULL,
    coupon_id    BIGINT   NOT NULL,
    status       TINYINT  NOT NULL DEFAULT 0 COMMENT '0未用 1已用 2过期 3锁定',
    order_no     VARCHAR(32),
    receive_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    use_time     DATETIME,
    expire_time  DATETIME NOT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_status (user_id, status),
    KEY idx_coupon (coupon_id)
) ENGINE = InnoDB COMMENT '用户券';

DROP TABLE IF EXISTS t_activity;
CREATE TABLE t_activity (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    stall_id    BIGINT       NOT NULL,
    market_id   BIGINT,
    title       VARCHAR(64)  NOT NULL,
    content     VARCHAR(500),
    start_time  DATETIME     NOT NULL,
    end_time    DATETIME     NOT NULL,
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1进行中 0结束',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    KEY idx_stall (stall_id)
) ENGINE = InnoDB COMMENT '摊位活动';

DROP TABLE IF EXISTS t_post;
CREATE TABLE t_post (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT        NOT NULL,
    user_id     BIGINT        NOT NULL,
    market_id   BIGINT,
    stall_id    BIGINT,
    content     VARCHAR(1000) NOT NULL,
    images      JSON,
    like_count  INT           NOT NULL DEFAULT 0,
    status      TINYINT       NOT NULL DEFAULT 0 COMMENT '0待审 1发布 2屏蔽',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    KEY idx_status_time (status, create_time),
    KEY idx_stall (stall_id)
) ENGINE = InnoDB COMMENT '打卡笔记';

DROP TABLE IF EXISTS t_post_like;
CREATE TABLE t_post_like (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id     BIGINT   NOT NULL,
    user_id     BIGINT   NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_post_user (post_id, user_id)
) ENGINE = InnoDB COMMENT '笔记点赞';

DROP TABLE IF EXISTS t_follow;
CREATE TABLE t_follow (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL,
    stall_id    BIGINT   NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_stall (user_id, stall_id)
) ENGINE = InnoDB COMMENT '关注摊主';

-- ------------------------------------------------------------
-- 6. 治理
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_credit_rule;
CREATE TABLE t_credit_rule (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    code        VARCHAR(32)  NOT NULL COMMENT '规则编码',
    name        VARCHAR(64)  NOT NULL,
    event_type  VARCHAR(32)  NOT NULL COMMENT 'ATTENDANCE/COMPLAINT/ONTIME/INSPECTION',
    score_delta INT          NOT NULL COMMENT '正负分',
    enabled     TINYINT      NOT NULL DEFAULT 1,
    remark      VARCHAR(255),
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_code (tenant_id, code)
) ENGINE = InnoDB COMMENT '信用规则';

DROP TABLE IF EXISTS t_credit_record;
CREATE TABLE t_credit_record (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT      NOT NULL,
    stall_id    BIGINT      NOT NULL,
    rule_code   VARCHAR(32) NOT NULL,
    score_delta INT         NOT NULL,
    score_after INT         NOT NULL,
    biz_type    VARCHAR(32),
    biz_id      VARCHAR(64),
    remark      VARCHAR(255),
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_stall_rule_biz (stall_id, rule_code, biz_id),
    KEY idx_stall_time (stall_id, create_time)
) ENGINE = InnoDB COMMENT '信用流水';

-- ------------------------------------------------------------
-- 7. 运维 AIDBA
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_ops_metric;
CREATE TABLE t_ops_metric (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    metric_name  VARCHAR(64)   NOT NULL,
    metric_value DECIMAL(20,4) NOT NULL,
    tags         VARCHAR(255),
    collect_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_name_time (metric_name, collect_time)
) ENGINE = InnoDB COMMENT '运维指标';

DROP TABLE IF EXISTS t_ops_slow_sql;
CREATE TABLE t_ops_slow_sql (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    sql_text       TEXT          NOT NULL,
    db_name        VARCHAR(64),
    execute_time   DECIMAL(10,4) NOT NULL COMMENT '耗时（毫秒）',
    rows_examined  BIGINT        DEFAULT 0,
    rows_sent      BIGINT        DEFAULT 0,
    analyze_result VARCHAR(500),
    suggestion     VARCHAR(500),
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB COMMENT '慢 SQL';

DROP TABLE IF EXISTS t_ops_alert;
CREATE TABLE t_ops_alert (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    alert_type  VARCHAR(32)  NOT NULL,
    level       TINYINT      NOT NULL COMMENT '1提示 2警告 3严重',
    content     VARCHAR(500) NOT NULL,
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0待处理 1已认领 2已忽略',
    ack_time    DATETIME,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_status (status)
) ENGINE = InnoDB COMMENT '运维告警';

DROP TABLE IF EXISTS t_ops_knowledge;
CREATE TABLE t_ops_knowledge (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    title       VARCHAR(128) NOT NULL,
    content     TEXT         NOT NULL,
    tags        VARCHAR(128),
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB COMMENT '运维知识库';

-- ------------------------------------------------------------
-- 8. 通用：幂等 / 消息
-- ------------------------------------------------------------
DROP TABLE IF EXISTS t_idempotent;
CREATE TABLE t_idempotent (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    idem_key    VARCHAR(128) NOT NULL,
    biz_type    VARCHAR(32),
    result      TEXT,
    expire_time DATETIME,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_idem_key (idem_key)
) ENGINE = InnoDB COMMENT '幂等记录（DB 兜底）';

DROP TABLE IF EXISTS t_mq_consume_log;
CREATE TABLE t_mq_consume_log (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    msg_id       VARCHAR(64) NOT NULL,
    consumer     VARCHAR(64) NOT NULL,
    consume_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_msg_consumer (msg_id, consumer)
) ENGINE = InnoDB COMMENT '消息消费去重';

DROP TABLE IF EXISTS t_local_message;
CREATE TABLE t_local_message (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    msg_id          VARCHAR(64)  NOT NULL,
    exchange        VARCHAR(64)  NOT NULL,
    routing_key     VARCHAR(64)  NOT NULL,
    payload         TEXT         NOT NULL,
    status          TINYINT      NOT NULL DEFAULT 0 COMMENT '0待投递 1已确认 2失败',
    retry_count     INT          NOT NULL DEFAULT 0,
    next_retry_time DATETIME,
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_msg_id (msg_id),
    KEY idx_status_retry (status, next_retry_time)
) ENGINE = InnoDB COMMENT '本地消息表（事务性 Outbox）';