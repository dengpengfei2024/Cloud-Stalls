# 部署指南

## 1. 前置条件

| 依赖 | 版本 | 说明 |
|---|---|---|
| JDK | 17 | 后端编译与运行 |
| Maven | 3.9+ | 构建多模块工程 |
| Node.js | 18+ | 前端构建 |
| pnpm | 8+ | 前端包管理 |
| Docker | 20+ | 可选，用于一键启动中间件 |

## 2. 一键启动中间件

```bash
cd deploy
cp .env.example .env        # 按需修改密码与端口
docker compose up -d
docker compose ps           # 等待各容器 healthy
```

启动后：

| 组件 | 地址 | 说明 |
|---|---|---|
| MySQL | `127.0.0.1:3306` | 首次启动自动执行 `backend/sql/01_schema.sql` 与 `02_seed_data.sql` |
| Redis | `127.0.0.1:6379` | 无密码时留空 `CS_REDIS_PASSWORD` |
| RabbitMQ | `127.0.0.1:5672`，管理台 `15672` | 默认 `guest/guest`（仅本机可登录） |
| Nacos | `http://127.0.0.1:8848/nacos` | standalone 模式 |
| Elasticsearch | `http://127.0.0.1:9200` | 单节点，关闭安全认证 |

> 如果中间件装在虚拟机或远程主机，只需修改 `.env` 中的地址与口令，不改代码。

## 3. 启动后端

```bash
cd backend
mvn -DskipTests package
```

按依赖顺序启动（或直接在 IDEA 中运行各模块启动类）：

```text
cs-gateway  →  cs-user  →  cs-market  →  cs-product
            →  cs-trade  →  cs-marketing  →  cs-governance  →  cs-ops
```

```bash
java -jar cs-gateway/target/cs-gateway-1.0.0.jar
java -jar cs-user/target/cs-user-1.0.0.jar
# 其余服务同理
```

启动成功的标志：

- Nacos 控制台「服务列表」出现 8 个服务；
- `curl -X POST http://127.0.0.1:8080/api/v1/auth/sms-code -H "Content-Type: application/json" -d "{\"phone\":\"13800000021\"}"` 返回统一响应体（演示环境验证码会直接回显）；
- 日志中没有 `Connection refused` / `Access denied`。

## 4. 启动前端

开发模式：

```bash
cd frontend
pnpm install
pnpm dev          # http://localhost:5173，/api 代理到 127.0.0.1:8080
```

生产构建 + Nginx：

```bash
pnpm build        # 产物在 frontend/dist
```

将 `dist` 交给 Nginx（配置见 `deploy/nginx/nginx.conf`），`/api` 反代到网关 8080。若使用本地 hosts，可把 `cloud-stalls.local` 指向 `127.0.0.1`。

## 5. 环境变量

后端所有连接信息通过 `CS_*` 环境变量注入，完整列表见 `backend/.env.example`。关键项：

```bash
CS_DB_HOST=127.0.0.1
CS_DB_PASSWORD=change_me
CS_REDIS_PASSWORD=
CS_MQ_USER=guest
CS_MQ_PASSWORD=guest
CS_NACOS_ADDR=127.0.0.1:8848
CS_ES_HOSTS=http://127.0.0.1:9200
CS_JWT_SECRET=至少32字节的随机串
CS_INTERNAL_TOKEN=随机内部令牌
CS_SEATA_ENABLED=false
```

前端只有一项：`VITE_API_BASE_URL=/api`（见 `frontend/.env.example`）。

## 6. 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 服务启动报 Nacos 连接失败 | `CS_NACOS_ADDR` 未设置或 Nacos 未就绪 | 确认容器 healthy，或改为远程地址 |
| 启动报 `Access denied for user` | 数据库口令错误 | 核对 `CS_DB_USER` / `CS_DB_PASSWORD` |
| 后端时间比数据库晚 8 小时 | MySQL 时区不是东八区 | 连接串加 `serverTimezone=Asia/Shanghai`（默认已加） |
| 报 `NOAUTH Authentication required` | Redis 设了密码但未配置 | 设置 `CS_REDIS_PASSWORD`，或清空 Redis 密码 |
| 网关 404，业务服务日志无请求 | 路由前缀不匹配 | 检查请求路径是否以 `/api/v1/` 开头 |
| 前端页面正常但接口 404 | 代理未生效 | 确认 `VITE_API_BASE_URL=/api`，重启 dev server |
| 刷新子路由 404（生产） | Nginx 未配置 history 回退 | 加 `try_files $uri $uri/ /index.html` |
| 商品搜索报错但列表正常 | Elasticsearch 未启动 | 属预期降级，检查 ES 容器状态 |
| 下单提示「重复提交」 | 幂等键被复用 | 前端每次新请求生成新的 `Idempotency-Key` |
| 订单 30 分钟不自动关闭 | 延迟队列未消费 / 定时任务未开 | 检查 RabbitMQ 队列与 `TradeJob` 日志 |

## 7. 验证清单

1. 消费者登录拿到令牌，能浏览市集与摊位；
2. 同一时段并发下单，库存不会被扣成负数；
3. 同一幂等键重复下单，只落一张单；
4. 支付回调重复推送，订单只成功一次；
5. 下单不支付，等待超时后订单自动取消且库存回补；
6. 申请退款 → 审核通过 → 库存回补、券释放、资金流水新增；
7. 停掉 Elasticsearch，搜索自动降级为数据库查询。