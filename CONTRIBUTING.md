# 贡献指南

感谢关注 CloudStalls。这个项目以学习与演示为目标，欢迎提交 Issue 或 Pull Request。

## 本地开发

1. 按 [部署指南](docs/DEPLOYMENT.md) 启动中间件与后端；
2. 后端使用 JDK 17、Maven 3.9+；前端使用 Node 18+ 与 pnpm；
3. 修改代码前先建分支：`feature/xxx`、`fix/xxx`、`docs/xxx`。

```bash
git checkout -b feature/your-feature
```

## 提交规范

提交信息使用 `类型: 描述` 形式，类型限定如下：

| 类型 | 含义 |
|---|---|
| `feat` | 新功能 |
| `fix` | 缺陷修复 |
| `refactor` | 不改变行为的重构 |
| `perf` | 性能优化 |
| `docs` | 文档 |
| `test` | 测试 |
| `chore` | 构建、依赖、配置 |

示例：`fix(trade): 取消订单不再回减已售数`

## Pull Request 检查清单

- [ ] 只改与本次目标相关的文件，没有夹带格式化改动
- [ ] 涉及接口变更时同步更新 `docs/API.md`
- [ ] 涉及表结构变更时同步更新 `backend/sql/01_schema.sql` 与 `docs/DATABASE.md`
- [ ] 新增配置项时同步更新 `backend/.env.example` 与 README 的配置表
- [ ] 没有提交任何真实账号、口令、IP、密钥、日志或本地路径
- [ ] 代码能通过 `mvn -DskipTests package`；前端能通过 `pnpm build`

## 代码约定

- 后端分层：`controller → service → mapper`，跨服务调用只走 `cs-api` 中声明的 Feign 接口；
- 状态流转必须带旧值条件，不允许直接赋值；
- 涉及金额、库存、券的写操作必须说明失败补偿路径；
- 新增表必须声明租户字段，或者显式加入租户插件的忽略清单并写明原因；
- 前端请求统一走 `src/api` 的封装，不在组件里直接创建 axios 实例。

## 安全问题

请勿在公开 Issue 中披露安全漏洞，处理方式见 [SECURITY.md](SECURITY.md)。