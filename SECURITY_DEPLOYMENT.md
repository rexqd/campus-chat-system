# 安全部署清单

## 上线前必须完成

1. 立即吊销并重新生成历史中出现过的百度、智谱等 API 密钥；仅删除当前文件中的密钥不能使旧密钥失效。
2. 不要提交 `chat.sql`。该文件是本地数据快照，包含示例密码、手机号、聊天内容和文件元数据。生产环境应使用脱敏后的结构迁移。
3. 备份数据库并清理重复用户名，再启用 Flyway。`V2__security_and_performance_indexes.sql` 会为用户名增加唯一约束并建立消息、文件和签到索引。
4. 为所有仍使用历史明文密码或弱密码的账号执行密码重置。旧账号首次成功登录时会自动升级为 PBKDF2 哈希，但弱密码本身不会自动变强。
5. 配置 HTTPS/WSS，并将 `AUTH_COOKIE_SECURE` 设为 `true`。HTTP JWT 只保存在 HttpOnly Cookie 中，WebSocket URL 只包含 30 秒有效且只能使用一次的票据。

## 后端环境变量

以 `springboot/.env.example` 为清单，在进程管理器、容器或部署平台中注入环境变量。Spring Boot 不会自动读取这个 `.env.example` 文件。

至少设置：

- `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`
- 首次部署可临时设置 `BOOTSTRAP_ADMIN_USERNAME`、`BOOTSTRAP_ADMIN_PASSWORD`；管理员创建后立即从运行环境删除
- `CORS_ALLOWED_ORIGINS`
- `AUTH_COOKIE_SECURE=true`、`AUTH_COOKIE_SAME_SITE=Lax`
- `FILE_STORAGE_PATH`、`GROUP_FILE_STORAGE_PATH`
- 实际使用的 AI 服务密钥

全新空数据库会自动执行 V1、V2、V3，无需导入包含历史数据的 `chat.sql`。首次接入现有数据库时，先完成备份和重复用户名清理，再让 Flyway 建立 V1 基线并执行后续迁移。

## 前端环境变量

根据 `vue/.env.example` 设置 `VUE_APP_API_BASE_URL` 和 `VUE_APP_WS_BASE_URL`。生产环境应分别使用 `https://` 与 `wss://` 地址。

## 验证命令

```bash
cd springboot && mvn clean test
cd ../vue && npm run build
```
