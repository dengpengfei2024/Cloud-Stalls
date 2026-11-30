# 部署目录

| 文件 | 用途 |
|---|---|
| `docker-compose.yml` | 一键启动 MySQL / Redis / RabbitMQ / Nacos / Elasticsearch |
| `.env.example` | compose 使用的环境变量模板（复制为 `.env`） |
| `nginx/nginx.conf` | 生产前端静态托管 + `/api` 反代 + SSE 不缓冲示例 |

## 快速使用

```bash
cd deploy
cp .env.example .env
docker compose up -d
docker compose ps
```

MySQL 首次启动会把 `../backend/sql/01_schema.sql` 与 `02_seed_data.sql` 自动导入（compose 会把该目录挂到容器初始化目录，按文件名顺序执行）。

## 注意

- 这是**本地开发编排**：单实例、无副本、无 TLS、口令写在 `.env`；
- `deploy/data/` 是数据卷目录，已在根 `.gitignore` 中排除；
- 演示数据使用 `CURDATE()` / `NOW()` 生成日期，隔天需要重新导入 `02_seed_data.sql`；
- 若中间件装在远程主机，可只保留后端与前端，把 `backend/.env.example` 中的地址改成远程即可。