# 云上小摊 CloudStalls

> 面向市集 / 夜市运营方的**多租户 SaaS 交易与运营系统**：把摊位资源、分时产能、下单支付、退款资金、营销内容、信用治理和运维监控搬上线上，一套部署服务多个运营方。
>
> 三条工程约束贯穿全项目：**不超卖、不丢单、可追溯**。

<p>
  <img alt="Java" src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white">
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white">
  <img alt="Spring Cloud" src="https://img.shields.io/badge/Spring%20Cloud-2023.0-6DB33F?logo=spring&logoColor=white">
  <img alt="Vue" src="https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs&logoColor=white">
  <img alt="MySQL" src="https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white">
  <img alt="Redis" src="https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white">
  <img alt="RabbitMQ" src="https://img.shields.io/badge/RabbitMQ-3.13-FF6600?logo=rabbitmq&logoColor=white">
  <img alt="Elasticsearch" src="https://img.shields.io/badge/Elasticsearch-7.12-005571?logo=elasticsearch&logoColor=white">
  <img alt="License" src="https://img.shields.io/badge/License-MIT-blue">
</p>

---

## ✨ 核心特性

| 能力 | 实现要点 |
|---|---|
| **库存三阶段控制** | 时段产能放 Redis，Lua 脚本原子**预扣**；支付成功时条件更新订单并**确认**已售数；取消 / 超时 / 拒单 / 退款四条路径共用幂等脚本**回补**。Redis 丢失时按「产能 − 已售 − 在途未支付」重建，并每 5 分钟对账。 |
| **订单状态机 + 可靠消息** | 订单 0~8 九个状态，流转全部走「旧状态写进 WHERE」的条件更新；业务表与本地消息表**同库同事务**落库，投递靠发布确认 + 路由失败回调 + 定时重投；延迟队列（TTL + 死信）实现 30 分钟自动关单；消费端手动 ack + 去重表。 |
| **五层幂等** | 客户端幂等键 + Redis「处理中/结果」状态机 → 订单唯一索引（`uk_user_idem`）→ 状态条件更新 → 消费去重表（`t_mq_consume_log`）→ 业务单据号唯一，覆盖重复提交、重复回调、重复消费、重复退款。 |
| **缓存三件套 + 多级缓存** | 本地缓存（Caffeine）→ Redis → DB 三级读取；空值缓存 + 布隆过滤器防穿透，分布式锁互斥重建防击穿，TTL 随机抖动防雪崩；写路径「删除 + 500ms 延迟双删」。 |
| **退款与资金闭环** | 退款单 0/1/2/3 状态机，用户申请 → 商户/平台审核 → 模拟渠道退款；订单、支付单、退款单、资金流水**单库同事务**，退款成功回补库存、释放优惠券，资金流水只增不改用于对账与看板。 |
| **统一鉴权与多租户** | Gateway 验签 + 注入身份头；服务内拦截器校验 token 版本号（登出即失效，Redis 版本号 + 7 天 TTL）与角色；MyBatis-Plus 租户插件自动拼接 `tenant_id`，17 张表按规则忽略。 |
| **运维与可观测** | 指标采集、慢 SQL 规则诊断、健康分看板、知识库检索（`cs-ops`），独立于交易链路。 |
| **搜索** | 商品检索走 Elasticsearch（倒排索引 + 相关性打分），不可用时**显式降级**为 MySQL 模糊查询。 |

## 🏗️ 系统架构

```mermaid
flowchart TB
    C[四端前端<br/>消费者 / 摊主 / 运营 / 运维] --> NG[Nginx<br/>静态资源 + /api 反代]
    NG --> GW[cs-gateway :8080<br/>JWT 验签 / 路由 / traceId]

    subgraph SVC[业务服务]
        U[cs-user :8081<br/>认证 / 用户]
        M[cs-market :8082<br/>市集 / 摊位 / 出勤]
        P[cs-product :8083<br/>商品 / 搜索]
        T[cs-trade :8084<br/>订单 / 库存 / 退款]
        K[cs-marketing :8085<br/>券 / 内容 / 榜单]
        G[cs-governance :8086<br/>信用 / 看板]
        O[cs-ops :8087<br/>指标 / 慢 SQL]
    end

    GW --> U & M & P & T & K & G & O

    subgraph INFRA[基础设施]
        DB[(MySQL)]
        RD[(Redis)]
        MQ[(RabbitMQ)]
        ES[(Elasticsearch)]
        NA[(Nacos)]
    end

    T --> DB & RD & MQ
    P --> ES
    U & M & P & T & K & G & O -.-> NA
    GW -.-> NA
```

## 🧱 技术栈

**后端**

| 分类 | 技术 | 版本 |
|---|---|---|
| 语言 / 运行时 | Java | 17 |
| 基础框架 | Spring Boot | 3.2.12 |
| 微服务 | Spring Cloud / Spring Cloud Alibaba | 2023.0.3 / 2023.0.3.4 |
| 注册中心 | Nacos | 2.1.0 |
| 网关 | Spring Cloud Gateway | 随 Cloud |
| 服务调用 | OpenFeign + LoadBalancer + Sentinel 降级 | 随 Cloud |
| 数据访问 | MyBatis-Plus | 3.5.7 |
| 数据库 | MySQL | 8.x |
| 缓存 | Redis / Caffeine | 7+ / 随 Spring |
| 分布式锁 | Redisson | 3.30.0 |
| 消息 | RabbitMQ | 3.13.7 |
| 搜索 | Elasticsearch | 7.12.1 |
| 认证 | JJWT | 0.12.6 |
| 分布式事务 | Seata（可选，默认关闭） | 2.0.0 client |

**前端**

| 技术 | 版本 | 用途 |
|---|---|---|
| Vue | 3.5 | 四端页面 |
| Vite | 5.4 | 开发与构建 |
| Vue Router / Pinia | 4.6 / 2.3 | 路由与状态 |
| Element Plus | 2.14 | 组件库 |
| Axios | 1.21 | 请求封装与拦截器 |
| ECharts | 5.6 | 看板图表 |

## 📁 目录结构

```text
Cloud-Stalls/
├─ backend/                  # Spring Cloud 后端（Maven 多模块）
│  ├─ cs-common/             # 通用：响应体、异常、JWT、上下文、MyBatis-Plus 配置
│  ├─ cs-api/                # 服务间 Feign 契约与 DTO
│  ├─ cs-gateway/            # 网关 :8080
│  ├─ cs-user/               # 认证与用户 :8081
│  ├─ cs-market/             # 市集 / 摊位 / 出勤 :8082
│  ├─ cs-product/            # 商品与搜索 :8083
│  ├─ cs-trade/              # 订单 / 库存 / 退款 / 资金 :8084
│  ├─ cs-marketing/          # 券 / 内容 / 榜单 :8085
│  ├─ cs-governance/         # 信用与看板 :8086
│  ├─ cs-ops/                # 指标 / 慢 SQL / 知识库 :8087
│  └─ sql/                   # 01_schema.sql（33 张表） / 02_seed_data.sql
├─ frontend/                 # Vue 3 四端前端
│  └─ src/{api,components,layouts,router,stores,styles,views}
├─ deploy/                   # docker-compose、Nginx 配置、环境变量示例
├─ docs/                     # 架构、部署、接口、数据模型说明
└─ .github/workflows/        # CI：后端编译 + 前端构建
```

## 🚀 快速开始

### 1. 启动中间件

```bash
cd deploy
cp .env.example .env          # 修改其中的密码，再启动
docker compose up -d
```

启动内容：MySQL（自动导入 `backend/sql/*.sql`）、Redis、RabbitMQ（含管理台）、Nacos、Elasticsearch。

### 2. 启动后端

```bash
# 需 JDK 17
cd backend
mvn -DskipTests package
java -jar cs-gateway/target/cs-gateway-1.0.0.jar
# 另开终端，按顺序启动各业务服务
java -jar cs-user/target/cs-user-1.0.0.jar
# ...
```

或直接在 IDEA 中按 `Gateway → user → market → product → trade → marketing → governance → ops` 顺序运行启动类。

### 3. 启动前端

```bash
cd frontend
pnpm install
pnpm dev        # http://localhost:5173
```

## ⚙️ 配置

所有中间件连接都通过环境变量注入，默认值仅用于本地开发，**不要直接用于生产**。常用变量见 [`backend/.env.example`](backend/.env.example)：

| 变量 | 说明 |
|---|---|
| `CS_DB_HOST` / `CS_DB_PORT` / `CS_DB_NAME` / `CS_DB_USER` / `CS_DB_PASSWORD` | MySQL 连接 |
| `CS_REDIS_HOST` / `CS_REDIS_PORT` / `CS_REDIS_PASSWORD` | Redis 连接 |
| `CS_MQ_HOST` / `CS_MQ_PORT` / `CS_MQ_USER` / `CS_MQ_PASSWORD` | RabbitMQ 连接 |
| `CS_NACOS_ADDR` | Nacos 地址 |
| `CS_ES_HOSTS` / `CS_ES_INDEX` | Elasticsearch 地址与索引 |
| `CS_JWT_SECRET` | JWT 签名密钥（≥ 32 字节，生产必须替换） |
| `CS_INTERNAL_TOKEN` | 服务间内部调用令牌（生产必须替换） |
| `CS_SEATA_ENABLED` / `CS_SEATA_ADDR` | 是否启用 Seata 与 TC 地址，默认关闭 |

> ⚠️ 仓库中所有默认密钥、口令都是**开发占位符**，部署到任何可访问环境前必须通过环境变量覆盖。

## 🧪 测试与验证

本仓库目前**没有单元测试**，正确性依赖「设计约束 + 故障推演 + 手工验证」，这一点在 [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) 的「已知限制」里写明了。可复现的验证路径：

1. 并发下单同一时段，确认不会超卖（Redis 余量扣减正确）；
2. 重复提交同一幂等键，确认只落一张单、第二次直接返回原单；
3. 支付回调重复投递，确认只成功一次；
4. 下单后不支付，等待 30 分钟（或把延迟配置调小），确认自动关单并回补库存；
5. 停掉 Elasticsearch，确认商品搜索降级为数据库查询仍然可用。

## 📚 文档

- [架构设计](docs/ARCHITECTURE.md)：服务边界、请求链路、一致性与幂等设计
- [部署指南](docs/DEPLOYMENT.md)：中间件、后端、前端、Nginx 的完整启动与排错
- [接口说明](docs/API.md)：接口分组、鉴权约定、错误码
- [数据模型](docs/DATABASE.md)：33 张表分域说明与关键约束

## 🗺️ Roadmap

- [ ] 为核心链路补充集成测试（Testcontainers 起 Redis / MySQL，覆盖超卖与重复回调）
- [ ] 定时任务换成分片调度（多实例不重复执行）
- [ ] 库存 key 加同分片标记，支持 Redis Cluster
- [ ] 本地缓存跨实例失效广播
- [ ] 支付与退款接入真实渠道（当前为模拟渠道）
- [ ] 补可观测性：追踪号落库、关键链路耗时埋点、死信队列人工消费入口

## ⚠️ 已知限制

- 支付、退款为**模拟渠道**，不接真实支付；短信验证码在 mock 模式下直接回显。
- 没有生产流量与压测数据，中间件以单实例部署，不具备高可用。
- 分布式事务框架已接入但**默认关闭**，主链路采用「本地事务 + 补偿 + 对账」的最终一致方案。
- 多租户为共享库共享表方案（`tenant_id` 行级隔离），未做分库分表。

## 📄 License

本项目基于 [MIT License](LICENSE) 开源。

> 仓库中的业务数据、手机号、账号均为演示数据，不涉及真实用户信息。