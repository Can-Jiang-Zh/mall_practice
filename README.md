# Mall Practice

面向 PC 浏览器的小型电商学习项目，用于配合 Claude Code 练习 OpenSpec 1.7 的规范驱动开发。

- 后端：Java 21 / Spring Boot 3 / Maven / Spring Data JPA / Flyway / PostgreSQL
- 前端：Vue 3 / TypeScript / Vite / Pinia / Vue Router / Axios / Element Plus
- 规格与变更历史：见 `openspec/`

当前进度：`bootstrap-project` 变更提供可运行的工程骨架（数据库 + 后端 + 前端 + 健康检查 + 测试基线）。尚未实现任何业务能力。

## 前置条件

| 工具 | 版本 |
|------|------|
| Docker（含 Compose） | 运行中的守护进程 |
| JDK | 21 |
| Node.js | LTS（18+，已在 22 上验证） |

## 默认端口

| 组件 | 端口 | 覆盖方式 |
|------|------|----------|
| PostgreSQL | 5432 | `DB_PORT` 环境变量（compose）+ 后端 `DB_URL` |
| 后端 | 8080 | `server.port`（application.yml 或 `--server.port=`） |
| 前端 | 5173 | `vite.config.ts` 的 `server.port`，并同步其 proxy target |

> **本机 5432 已被占用时**（例如已有其他 PostgreSQL，`docker compose up` 报
> `port is already allocated`）：用 `DB_PORT` 指定另一个宿主端口，并让后端用 `DB_URL`
> 指向它。例如用 5433：
>
> ```bash
> DB_PORT=5433 docker compose up -d db
> cd backend
> DB_URL=jdbc:postgresql://localhost:5433/mall ./mvnw spring-boot:run
> ```

## 本地启动

### 1. 启动数据库

```bash
docker compose up -d db
```

数据库：`mall`，用户名/密码：`mall` / `mall`（仅限本地开发，请勿用于任何真实环境）。

### 2. 启动后端

```bash
cd backend
./mvnw spring-boot:run
```

- 启动时 Flyway 自动执行 `V1__baseline` 迁移。
- 数据库连接默认指向 `localhost:5432`，可用环境变量覆盖：
  `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`。

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

打开 http://localhost:5173 ，健康检查演示页会经 Vite proxy 调用后端
`/actuator/health`，并展示 加载 / 成功 / 错误 三态。

## 验证

```bash
# 后端健康检查（直连）
curl http://localhost:8080/actuator/health          # => {"status":"UP"}

# 经前端 dev proxy 访问（前端需在运行）
curl http://localhost:5173/actuator/health          # => {"status":"UP"}
```

## 测试

```bash
# 后端集成冒烟（需要本机 Docker：使用 Testcontainers 启动临时 PostgreSQL）
cd backend && ./mvnw test

# 前端单元测试（Vitest）
cd frontend && npm run test
```

> 说明：后端集成测试通过 Testcontainers 拉起临时 PostgreSQL，需要运行中的 Docker。
> 极新的 Docker Engine（如 29.x）移除了旧的远程 API 版本，而 docker-java 默认以过旧版本
> 探测；项目已在 `backend/pom.xml` 的 Surefire 配置中注入 `api.version=1.44` 解决此问题，
> `./mvnw test` 无需额外参数即可运行。如运行在更旧的 Docker 上，可用
> `./mvnw test -Ddocker.api.version=<版本>` 覆盖。

## 停止

```bash
docker compose down          # 停止数据库（保留数据卷）
docker compose down -v       # 停止并删除数据卷
```
