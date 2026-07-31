# 校园智能即时通讯系统

一个面向校园协作场景的前后端分离即时通讯项目。系统提供单聊、群聊、课程群管理、公告、投票、签到、文件共享、消息提醒和 AI 助手，并针对身份认证、权限隔离、文件上传与前端加载性能做了加固。

## 功能概览

- 单聊与群聊：WebSocket 实时通信、未读消息、引用、撤回、转发、搜索和聊天记录导出
- 群组协作：成员管理、管理员与禁言、群公告、群投票、群文件共享
- 课堂签到：普通签到和基于经纬度、签到半径的位置签到
- 消息提醒：声音、振动、浏览器通知和免打扰时段
- AI 助手：支持智谱和百度兼容接口，可在单聊或群聊中使用
- 用户体系：学生自助注册，管理员维护教师及其他账号
- 管理后台：用户、系统通知和运行统计管理

## 技术栈

| 模块 | 技术 |
| --- | --- |
| 前端 | Vue 2.6、Vue Router、Element UI、Axios |
| 后端 | Java 17、Spring Boot 2.7、MyBatis、通用 Mapper、PageHelper |
| 实时通信 | Spring WebSocket |
| 数据库 | MySQL 8、Flyway |
| 安全 | HttpOnly Cookie、JWT、PBKDF2、接口与群资源权限校验 |
| 测试与构建 | Maven、Vue CLI、GitHub Actions |

## 项目结构

```text
.
├── springboot/                         # Spring Boot 后端
│   ├── src/main/java/com/example/
│   ├── src/main/resources/
│   │   ├── db/migration/               # Flyway 数据库迁移
│   │   └── mapper/                     # MyBatis XML
│   └── .env.example                    # 后端环境变量清单
├── vue/                                # Vue 前端
│   ├── src/components/
│   ├── src/views/
│   ├── src/plugins/element/            # Element UI 按路由加载
│   └── .env.example                    # 前端环境变量示例
├── .github/workflows/ci.yml            # GitHub Actions
└── SECURITY_DEPLOYMENT.md              # 生产安全清单
```

## 本地运行

### 1. 环境要求

- JDK 17
- Maven 3.8+
- Node.js 18 或 20
- npm 9+
- MySQL 8.0

### 2. 创建数据库

```sql
CREATE DATABASE chat
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

不需要导入仓库根目录中的历史 SQL 文件。后端首次启动时，Flyway 会自动执行：

- `V1__initial_schema.sql`：创建不含任何历史用户或聊天数据的干净结构
- `V2__security_and_performance_indexes.sql`：增加唯一约束和查询索引
- `V3__expand_message_and_description_columns.sql`：扩展长消息与文件描述字段

### 3. 配置并启动后端

参考 [`springboot/.env.example`](springboot/.env.example) 在 IDE、Shell、进程管理器或部署平台中设置环境变量。Spring Boot 不会自动读取 `.env.example`。

本地开发最少需要设置：

```bash
export DB_URL='jdbc:mysql://localhost:3306/chat?useUnicode=true&characterEncoding=utf-8&allowMultiQueries=false&useSSL=false&serverTimezone=GMT%2b8&allowPublicKeyRetrieval=false'
export DB_USERNAME='root'
export DB_PASSWORD='your_database_password'

# 仅首次启动使用，密码必须为 8-72 位且同时包含字母和数字
export BOOTSTRAP_ADMIN_USERNAME='admin'
export BOOTSTRAP_ADMIN_PASSWORD='replace_with_a_strong_password'
```

启动后端：

```bash
cd springboot
mvn spring-boot:run
```

默认地址为 `http://localhost:18080`。首次管理员创建成功后，应从运行环境中删除 `BOOTSTRAP_ADMIN_USERNAME` 和 `BOOTSTRAP_ADMIN_PASSWORD`；后续启动不会覆盖已有账号。

### 4. 配置并启动前端

开发环境默认值已经指向本地后端，也可以按需创建 `vue/.env.local`：

```dotenv
VUE_APP_API_BASE_URL=http://localhost:18080
VUE_APP_WS_BASE_URL=ws://localhost:18080
```

```bash
cd vue
npm ci
npm run serve
```

浏览器访问 `http://localhost:8080`，使用刚创建的管理员登录。普通用户也可以从注册页创建学生账号。

## AI 助手配置

AI 功能不是系统启动的必需项。未配置密钥时，聊天与群组功能仍可正常使用，AI 助手会提示服务未配置。

选择智谱：

```bash
export AI_PROVIDER='zhipu'
export ZHIPU_AI_API_KEY='your_api_key'
```

选择百度兼容接口：

```bash
export AI_PROVIDER='baidu'
export BAIDU_AI_API_KEY='your_api_key'
```

`qwen` 配置项目前是预留接口，尚未实现完整调用逻辑。

## 验证

后端测试：

```bash
cd springboot
mvn test
```

前端生产构建：

```bash
cd vue
npm run build
```

推送或提交 Pull Request 时，[GitHub Actions](.github/workflows/ci.yml) 会自动执行这两项检查。

## 安全设计

- JWT 只写入 `HttpOnly` Cookie，前端脚本不保存令牌
- WebSocket 使用 30 秒有效、只能消费一次的连接票据
- 密码使用带随机盐的 PBKDF2 哈希，历史明文密码在成功登录后自动迁移
- 自助注册只能创建学生账号，管理操作和群资源访问均由后端鉴权
- 上传文件限制为 20 MB，并校验扩展名、文件名、路径和图片签名
- 聊天内容按纯文本渲染，减少存储型 XSS 风险
- 登录、验证码等敏感接口配置了限流策略

生产环境上线前请完整阅读 [`SECURITY_DEPLOYMENT.md`](SECURITY_DEPLOYMENT.md)，特别是 HTTPS、Cookie、CORS、数据库备份和历史密钥吊销部分。

## 数据与隐私

以下内容已通过 `.gitignore` 排除，不会进入 Git 仓库：

- 本地数据库快照 `chat.sql`
- 用户上传的图片、文档和群文件
- `.env`、API 密钥和数据库凭据
- `node_modules`、`target` 和 `dist` 构建产物

请勿为了演示方便取消这些忽略规则。需要演示数据时，应单独制作不含真实姓名、手机号、密码、聊天记录和文件元数据的脱敏种子数据。

## 部署提示

- API 与 WebSocket 分别使用 `https://` 和 `wss://`
- 设置 `AUTH_COOKIE_SECURE=true`
- 同站部署使用 `AUTH_COOKIE_SAME_SITE=Lax`；确需跨站时使用 `None` 并强制 HTTPS
- `CORS_ALLOWED_ORIGINS` 只填写实际前端域名，不要使用通配符
- 上传目录放在应用源码目录之外，并做好容量限制、备份和恶意文件扫描

## 后续路线

当前版本已经适合作为课程项目或二次开发基础。后续较大的升级方向包括：

- 将 Vue 2 / Element UI 迁移到 Vue 3 / Element Plus
- 将 Spring Boot 2.7 迁移到 Spring Boot 3，并升级老旧依赖
- 为核心 Controller 增加基于 MockMvc 和 Testcontainers 的集成测试
- 增加 Docker Compose、对象存储和生产可观测性配置

## 许可证

当前仓库尚未附加开源许可证。在添加许可证前，代码默认保留全部权利；如果计划允许他人复制、修改或分发，请根据用途选择 MIT、Apache-2.0 或其他合适许可证。
