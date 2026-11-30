# 接口说明

## 1. 通用约定

**统一响应体**

```json
{ "code": 0, "message": "ok", "data": {} }
```

- `code = 0` 表示业务成功；HTTP 200 不代表业务成功（例如库存不足也是 200）。
- 分页响应 `data = { "records": [], "total": 0, "page": 1, "size": 10 }`。

**鉴权**

| 头 | 说明 |
|---|---|
| `Authorization: Bearer <token>` | 登录后由 `cs-user` 签发，网关验签 |
| `X-User-Id` / `X-Tenant-Id` / `X-User-Type` / `X-Token-Version` | 网关验签后**覆盖写入**，客户端自带会被清除 |
| `X-Internal-Token` | 服务间 `/internal/**` 调用凭证，不对外暴露 |
| `Idempotency-Key` | 下单等写接口的幂等键，同一键 24 小时内只落一单 |

**角色**

`user_type`：`1` 平台超管、`2` 运营方管理员、`3` 摊主、`4` 消费者。管理端接口要求 1/2，商户端要求 3，用户端要求 4。

## 2. 接口分组

### 认证与用户（`cs-user`）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/auth/sms-code` | 发送验证码（60 秒限频，5 分钟有效） |
| POST | `/api/v1/auth/login` | 手机号 + 验证码登录，返回 token |
| POST | `/api/v1/auth/logout` | 登出，令牌版本号 +1 |
| GET/PUT | `/api/v1/user/profile` | 查看 / 修改个人资料 |
| POST | `/api/v1/common/upload` | 文件上传（`/files/**` 静态访问） |

### 市集与摊位（`cs-market`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/user/markets/**` | 市集列表与详情 |
| GET | `/api/v1/user/stalls/**` | 摊位详情（多级缓存）、摊位商品 |
| POST | `/api/v1/merchant/apply` | 摊主入驻申请 |
| GET/PUT | `/api/v1/merchant/stall/**` | 摊主维护自己的摊位 |
| POST | `/api/v1/merchant/attendance/**` | 出摊打卡（Bitmap 记录） |
| GET/PUT | `/api/v1/merchant/subscription/**` | 摊位套餐 |
| GET/POST | `/api/v1/admin/markets/**`、`/admin/zones/**`、`/admin/stalls/**` | 运营方管理市集、区域、摊位与审核 |

### 商品与搜索（`cs-product`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/user/products/**` | 商品详情与列表 |
| GET | `/api/v1/user/search/**` | 商品搜索（ES，异常降级 MySQL） |
| GET/POST/PUT | `/api/v1/merchant/products/**` | 摊主商品管理 |
| POST | `/api/v1/admin/search/reindex` | 重建搜索索引 |

### 交易（`cs-trade`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/user/stalls/*/slots` | 某摊位可选时段与余量 |
| POST | `/api/v1/user/orders` | 下单（需 `Idempotency-Key`） |
| GET | `/api/v1/user/orders`、`/user/orders/{orderNo}` | 订单列表与详情 |
| POST | `/api/v1/user/orders/{orderNo}/cancel` | 取消订单 |
| POST | `/api/v1/user/orders/{orderNo}/pay` | 发起支付（模拟渠道） |
| GET | `/api/v1/user/orders/{orderNo}/stream` | SSE 订单状态推送 |
| POST | `/api/v1/open/pay/callback/{channel}` | 支付回调（HMAC 验签） |
| POST | `/api/v1/open/pay/mock-success/{orderNo}` | 演示用：直接模拟支付成功 |
| POST | `/api/v1/merchant/orders/**` | 接单、拒单、出餐、核销 |
| GET/POST | `/api/v1/merchant/slots/**` | 时段与产能维护 |
| POST | `/api/v1/user/orders/{orderNo}/refund`、`/merchant/refunds/**`、`/admin/refunds/**` | 退款申请与审核 |
| GET | `/api/v1/merchant/statistics/**`、`/merchant/finance/**`、`/admin/finance/**` | 经营与资金看板 |

### 营销（`cs-marketing`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET/POST | `/api/v1/merchant/coupons/**`、`/merchant/activities/**` | 券与活动管理 |
| POST | `/api/v1/user/coupons/{id}/receive` | 领券（Lua 原子扣减，防超发） |
| GET | `/api/v1/user/coupons/**` | 我的券 |
| GET/POST | `/api/v1/user/posts/**`、`/user/follows/**` | 笔记与关注 |
| GET | `/api/v1/user/rank/**` | 热销榜（ZSet） |
| POST | `/api/v1/admin/posts/**` | 内容审核 |

### 治理与运维（`cs-governance` / `cs-ops`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/admin/dashboard/**` | 运营看板 |
| GET/POST | `/api/v1/admin/credit/**` | 信用规则与记录 |
| GET | `/api/v1/admin/ops/**` | 指标、慢 SQL、告警、知识库 |

## 3. 错误码

分段规则：`0` 成功、`10xxx` 认证权限、`20xxx` 参数、`30xxx` 业务规则、`40xxx` 外部依赖、`50xxx` 系统异常。

| 码 | 含义 | 码 | 含义 |
|---|---|---|---|
| 10001 | 未登录或登录已失效 | 30005 | 摊位未营业 |
| 10002 | token 已过期 | 30006 | 套餐无权限 |
| 10003 | 无权限 | 30007 | 优惠券不可用 |
| 10004 | 租户不匹配 | 30008 | 当前订单不支持退款 |
| 20001 | 参数校验失败 | 30009 | 退款单状态不允许该操作 |
| 20002 | 文件类型不支持 | 30010 | 该订单已有处理中的退款申请 |
| 20003 | 资源不存在 | 40001 | 支付回调验签失败 |
| 30001 | 库存不足 | 40002 | 第三方服务超时 |
| 30002 | 超出限购 | 40003 | 消息发送失败 |
| 30003 | 订单状态不允许该操作 | 40004 | 搜索服务暂不可用 |
| 30004 | 重复提交 | 50000 | 系统异常 |

## 4. 示例

```bash
# 1. 发送验证码
curl -X POST http://127.0.0.1:8080/api/v1/auth/sms-code \
  -H "Content-Type: application/json" -d '{"phone":"13800000021"}'

# 2. 登录
curl -X POST http://127.0.0.1:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"phone":"13800000021","code":"123456"}'

# 3. 下单（带幂等键）
curl -X POST http://127.0.0.1:8080/api/v1/user/orders \
  -H "Authorization: Bearer <token>" \
  -H "Idempotency-Key: web-20260101-0001" \
  -H "Content-Type: application/json" \
  -d '{"stallId":1,"slotId":1,"items":[{"productId":1,"quantity":2}]}'
```

> 演示环境开启短信 mock 时，验证码会在发送接口的响应与日志中直接给出。